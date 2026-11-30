
package com.esfocar.esfocar_api.security;

import com.esfocar.esfocar_api.entity.Usuario;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private long expiration;

    // Obtener la clave secreta , recuperando la clave secreta desde el archivo de propiedades y decodificándola desde Base64 a bytes, luego se utiliza para generar una clave HMAC-SHA.
    private SecretKey obtenerClave() {

        byte[] claveBytes = Decoders.BASE64.decode(secret);

        return Keys.hmacShaKeyFor(claveBytes);
    }

    // Generar token JWT ,creando un token JWT que contiene el identificador del usuario y su rol, con una fecha de emisión y una fecha de expiración, firmando el token con la clave secreta.
    public String generarToken(Usuario usuario) {

        Date ahora = new Date();

        return Jwts.builder()
                .subject(usuario.getIdUsuario().toString())
                .claim("rol", usuario.getRol().getNombre())
                .issuedAt(ahora)
                .expiration(
                        new Date(ahora.getTime() + expiration))
                .signWith(obtenerClave())
                .compact();
    }

    // Verificar firma y vigencia del token, comprobar la validez del token JWT verificando su firma y su fecha de expiración.
    private Claims obtenerClaims(String token) {

        return Jwts.parser()
                .verifyWith(obtenerClave())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // Obtener identificador del usuario, identificando el usuario a partir del token JWT decodificando el token y extrayendo el identificador del usuario del campo "sub" (subject) del token.
    public Integer obtenerIdUsuario(String token) {

        return Integer.valueOf(
                obtenerClaims(token).getSubject());
    }
}
