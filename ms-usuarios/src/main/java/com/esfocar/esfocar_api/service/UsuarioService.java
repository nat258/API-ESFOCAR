
package com.esfocar.esfocar_api.service;

import com.esfocar.esfocar_api.entity.Usuario;
import com.esfocar.esfocar_api.entity.Rol;

import com.esfocar.esfocar_api.repository.UsuarioRepository;
import com.esfocar.esfocar_api.repository.RolRepository;

import com.esfocar.esfocar_api.dto.RegistroUsuarioDTO;
import com.esfocar.esfocar_api.dto.CambiarRolDTO;
import com.esfocar.esfocar_api.dto.ActualizarUsuarioDTO;
import com.esfocar.esfocar_api.dto.UsuarioDTO;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Locale;
import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private static final List<String> ROLES_PERMITIDOS =
            List.of("ESTUDIANTE", "PROFESOR", "ADMINISTRADOR");

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    @PersistenceContext
    private EntityManager entityManager;

    // ==========================================
    // REGISTRAR NUEVO ESTUDIANTE
    // ==========================================

    @Transactional
    public UsuarioDTO registrarUsuario(
            RegistroUsuarioDTO dto) {

        // Normalizar y validar RUN
        String run = normalizarRun(dto.getRun());

        if (!validarRun(run)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El RUN ingresado no es valido");
        }

        // Normalizar correo
        String correo = dto.getCorreo()
                .trim()
                .toLowerCase(Locale.ROOT);

        // Verificar RUN duplicado
        if (usuarioRepository.existsByRun(run)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El RUN ya se encuentra registrado");
        }

        // Verificar correo duplicado
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El correo ya se encuentra registrado");
        }

        // Verificar limite de BCrypt
        if (dto.getPassword()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La contrasena supera el limite permitido");
        }

        // Asignar automaticamente el rol ESTUDIANTE
        Rol rol = rolRepository
                .findByNombre("ESTUDIANTE")
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                "No se encontro el rol ESTUDIANTE"));

        // Crear entidad Usuario
        Usuario usuario = new Usuario();

        usuario.setRun(run);
        usuario.setPrimerNombre(dto.getPrimerNombre().trim());
        usuario.setSegundoNombre(dto.getSegundoNombre());
        usuario.setPrimerApellido(dto.getPrimerApellido().trim());
        usuario.setSegundoApellido(dto.getSegundoApellido());
        usuario.setCorreo(correo);

        // Proteger contrasena mediante BCrypt
        usuario.setPasswordHash(
                passwordEncoder.encode(dto.getPassword()));

        usuario.setTelefono(dto.getTelefono());
        usuario.setFechaNacimiento(dto.getFechaNacimiento());
        usuario.setDireccion(dto.getDireccion());
        usuario.setRol(rol);
        usuario.setActivo(true);

        // Guardar usuario en Neon
        Usuario guardado =
                usuarioRepository.saveAndFlush(usuario);

        // Recuperar valores generados por PostgreSQL
        entityManager.refresh(guardado);

        return convertirADTO(guardado);
    }

    // ==========================================
    // LISTAR ESTUDIANTES ACTIVOS
    // ==========================================

    @Transactional(readOnly = true)
    public List<UsuarioDTO> listarEstudiantes() {

        return usuarioRepository
                .findByRol_NombreAndActivoTrue("ESTUDIANTE")
                .stream()
                .map(this::convertirADTO)
                .toList();
    }

    // ==========================================
    // BUSCAR USUARIO POR ID
    // ==========================================

    @Transactional(readOnly = true)
    public UsuarioDTO buscarPorId(Integer id) {

        Usuario usuario = obtenerUsuarioActivo(id);

        return convertirADTO(usuario);
    }

    @Transactional(readOnly = true)
    public void validarUsuarioActivo(Integer id) {
        obtenerUsuarioActivo(id);
    }

    // ==========================================
    // ACTUALIZAR USUARIO
    // ==========================================

    @Transactional
    public UsuarioDTO actualizarUsuario(
            Integer id,
            ActualizarUsuarioDTO dto) {

        // Buscar usuario activo
        Usuario usuario = obtenerUsuarioActivo(id);

        // Normalizar correo
        String correo = dto.getCorreo()
                .trim()
                .toLowerCase(Locale.ROOT);

        // Verificar que el correo no pertenezca
        // a otro usuario
        usuarioRepository
                .findByCorreoIgnoreCase(correo)
                .ifPresent(existente -> {

                    if (!existente.getIdUsuario().equals(id)) {

                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "El correo ya se encuentra registrado");
                    }
                });

        // Actualizar datos personales
        usuario.setPrimerNombre(dto.getPrimerNombre().trim());
        usuario.setSegundoNombre(dto.getSegundoNombre());
        usuario.setPrimerApellido(dto.getPrimerApellido().trim());
        usuario.setSegundoApellido(dto.getSegundoApellido());
        usuario.setCorreo(correo);
        usuario.setTelefono(dto.getTelefono());
        usuario.setFechaNacimiento(dto.getFechaNacimiento());
        usuario.setDireccion(dto.getDireccion());
        usuario.setFotoPerfilUrl(dto.getFotoPerfilUrl());

        // Guardar modificaciones en Neon
        Usuario actualizado =
                usuarioRepository.saveAndFlush(usuario);

        // Recuperar fecha de actualizacion
        // generada por PostgreSQL
        entityManager.refresh(actualizado);

        return convertirADTO(actualizado);
    }

    // ==========================================
    // CAMBIAR ROL ADMINISTRATIVO
    // ==========================================

    @Transactional
    public UsuarioDTO cambiarRol(
            Integer id,
            CambiarRolDTO dto) {

        Usuario usuario = obtenerUsuarioPorId(id);
        String nombreRol = dto.getRol();

        if (!ROLES_PERMITIDOS.contains(nombreRol)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El rol debe ser ESTUDIANTE, PROFESOR o ADMINISTRADOR");
        }

        Rol rol = rolRepository
                .findByNombre(nombreRol)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                "No se encontro el rol solicitado"));

        usuario.setRol(rol);

        Usuario actualizado =
                usuarioRepository.saveAndFlush(usuario);

        return convertirADTO(actualizado);
    }

    // ==========================================
    // REACTIVAR USUARIO
    // ==========================================

    @Transactional
    public UsuarioDTO reactivarUsuario(Integer id) {

        Usuario usuario = obtenerUsuarioPorId(id);

        if (Boolean.TRUE.equals(usuario.getActivo())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El usuario ya se encuentra activo");
        }

        usuario.setActivo(true);

        Usuario reactivado =
                usuarioRepository.saveAndFlush(usuario);

        return convertirADTO(reactivado);
    }

    // ==========================================
    // DESACTIVAR ESTUDIANTE
    // ELIMINACION LOGICA
    // ==========================================

    @Transactional
    public void desactivarUsuario(Integer id) {

        Usuario usuario = obtenerUsuarioActivo(id);

        // Impedir la desactivacion de administradores
        if (!"ESTUDIANTE".equals(
                usuario.getRol().getNombre())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo se permite desactivar estudiantes");
        }

        // Desactivar sin eliminar el registro
        usuario.setActivo(false);

        usuarioRepository.save(usuario);
    }

    // ==========================================
    // OBTENER USUARIO ACTIVO
    // ==========================================

    private Usuario obtenerUsuarioActivo(Integer id) {

        Usuario usuario = obtenerUsuarioPorId(id);

        if (!Boolean.TRUE.equals(usuario.getActivo())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "El usuario no se encuentra activo");
        }

        return usuario;
    }

    private Usuario obtenerUsuarioPorId(Integer id) {

        return usuarioRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Usuario no encontrado"));
    }

    // ==========================================
    // NORMALIZAR RUN
    // ==========================================

    public String normalizarRun(String run) {

        if (run == null) {
            return "";
        }

        String limpio = run
                .trim()
                .replace(".", "")
                .replace("-", "")
                .replace(" ", "")
                .toUpperCase(Locale.ROOT);

        if (limpio.length() < 2) {
            return limpio;
        }

        return limpio.substring(0, limpio.length() - 1)
                + "-"
                + limpio.charAt(limpio.length() - 1);
    }

    // ==========================================
    // VALIDAR RUN MEDIANTE MODULO 11
    // ==========================================

    public boolean validarRun(String run) {

        // Validar formato
        if (run == null ||
                !run.matches("^[1-9][0-9]{0,7}-[0-9K]$")) {

            return false;
        }

        String[] partes = run.split("-");

        String cuerpo = partes[0];
        char dvIngresado = partes[1].charAt(0);

        int suma = 0;
        int multiplicador = 2;

        // Recorrer RUN de derecha a izquierda
        for (int i = cuerpo.length() - 1; i >= 0; i--) {

            suma += Character.getNumericValue(
                    cuerpo.charAt(i)) * multiplicador;

            multiplicador++;

            if (multiplicador > 7) {
                multiplicador = 2;
            }
        }

        int resultado = 11 - (suma % 11);

        char dvCalculado;

        if (resultado == 11) {

            dvCalculado = '0';

        } else if (resultado == 10) {

            dvCalculado = 'K';

        } else {

            dvCalculado = Character.forDigit(resultado, 10);
        }

        return dvIngresado == dvCalculado;
    }

    // ==========================================
    // CONVERTIR ENTIDAD USUARIO A DTO
    // ==========================================

    public UsuarioDTO convertirADTO(Usuario usuario) {

        UsuarioDTO dto = new UsuarioDTO();

        dto.setIdUsuario(usuario.getIdUsuario());
        dto.setRun(usuario.getRun());
        dto.setPrimerNombre(usuario.getPrimerNombre());
        dto.setSegundoNombre(usuario.getSegundoNombre());
        dto.setPrimerApellido(usuario.getPrimerApellido());
        dto.setSegundoApellido(usuario.getSegundoApellido());
        dto.setCorreo(usuario.getCorreo());
        dto.setTelefono(usuario.getTelefono());
        dto.setFechaNacimiento(usuario.getFechaNacimiento());
        dto.setDireccion(usuario.getDireccion());
        dto.setFotoPerfilUrl(usuario.getFotoPerfilUrl());
        dto.setRol(usuario.getRol().getNombre());
        dto.setActivo(usuario.getActivo());
        dto.setFechaRegistro(usuario.getFechaRegistro());
        dto.setFechaActualizacion(usuario.getFechaActualizacion());

        return dto;
    }
}
