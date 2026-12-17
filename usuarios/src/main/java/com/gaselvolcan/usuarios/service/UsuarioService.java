package com.gaselvolcan.usuarios.service;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gaselvolcan.usuarios.dto.AutenticarRequest;
import com.gaselvolcan.usuarios.dto.CrearUsuarioRequest;
import com.gaselvolcan.usuarios.dto.PerfilRequest;
import com.gaselvolcan.usuarios.dto.RegistroUsuarioRequest;
import com.gaselvolcan.usuarios.dto.RolRequest;
import com.gaselvolcan.usuarios.dto.UsuarioResponse;
import com.gaselvolcan.usuarios.model.Usuario;
import com.gaselvolcan.usuarios.repository.UsuarioRepository;

@Service
public class UsuarioService {

    private static final Set<String> ROLES = Set.of("USER", "VENDEDOR", "ADMIN");

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository usuarios, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public UsuarioResponse autenticar(AutenticarRequest request) {
        Usuario usuario = usuarios.findByCorreoIgnoreCase(normalizar(request.correo()))
                .orElseThrow(() -> new BadCredentialsException("Credenciales inválidas"));

        if (!encoder.matches(request.password(), usuario.getPassword())) {
            throw new BadCredentialsException("Credenciales inválidas");
        }
        return respuesta(usuario);
    }

    @Transactional
    public UsuarioResponse registrar(RegistroUsuarioRequest request) {
        return crearUsuario(request.nombre(), request.correo(), request.telefono(),
                request.direccion(), request.password(), "USER");
    }

    @Transactional
    public UsuarioResponse crear(CrearUsuarioRequest request) {
        return crearUsuario(request.nombre(), request.correo(), request.telefono(),
                request.direccion(), request.password(), request.rol());
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarios.findAllByOrderByIdAsc().stream().map(this::respuesta).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse perfil(String correo) {
        return respuesta(buscarPorCorreo(correo));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscar(Long id, String correo, boolean administrador) {
        Usuario usuario = buscarEntidad(id);
        autorizar(usuario, correo, administrador);
        return respuesta(usuario);
    }

    @Transactional
    public UsuarioResponse actualizarPerfilPropio(String correo, PerfilRequest request) {
        Usuario usuario = buscarPorCorreo(correo);
        aplicarPerfil(usuario, request);
        return respuesta(usuario);
    }

    @Transactional
    public UsuarioResponse actualizarPerfil(Long id, PerfilRequest request, String correo, boolean administrador) {
        Usuario usuario = buscarEntidad(id);
        autorizar(usuario, correo, administrador);
        aplicarPerfil(usuario, request);
        return respuesta(usuario);
    }

    @Transactional
    public UsuarioResponse actualizarRol(Long id, RolRequest request, String correoAdministrador) {
        Usuario usuario = buscarEntidad(id);
        String nuevoRol = normalizarRol(request.rol());

        if (Objects.equals(usuario.getRol(), nuevoRol)) {
            return respuesta(usuario);
        }
        if (usuario.getCorreo().equalsIgnoreCase(correoAdministrador)) {
            throw new UsuarioConflictoException("No puede cambiar su propio rol");
        }
        if ("ADMIN".equals(usuario.getRol()) && usuarios.countByRol("ADMIN") <= 1) {
            throw new UsuarioConflictoException("Debe existir al menos un administrador");
        }
        usuario.setRol(nuevoRol);
        return respuesta(usuario);
    }

    @Transactional
    public void eliminar(Long id, String correoAdministrador) {
        Usuario usuario = buscarEntidad(id);
        if (usuario.getCorreo().equalsIgnoreCase(correoAdministrador)) {
            throw new UsuarioConflictoException("No puede eliminar su propia cuenta");
        }
        if ("ADMIN".equals(usuario.getRol()) && usuarios.countByRol("ADMIN") <= 1) {
            throw new UsuarioConflictoException("Debe existir al menos un administrador");
        }
        usuarios.delete(usuario);
    }

    private UsuarioResponse crearUsuario(
            String nombre,
            String correo,
            String telefono,
            String direccion,
            String password,
            String rol) {
        String correoNormalizado = normalizar(correo);
        if (usuarios.existsByCorreoIgnoreCase(correoNormalizado)) {
            throw new CorreoYaRegistradoException();
        }

        Usuario usuario = new Usuario();
        usuario.setCorreo(correoNormalizado);
        usuario.setNombre(nombre.trim());
        usuario.setTelefono(limpiar(telefono));
        usuario.setDireccion(limpiar(direccion));
        usuario.setPassword(encoder.encode(password));
        usuario.setRol(normalizarRol(rol));
        return respuesta(usuarios.save(usuario));
    }

    private Usuario buscarEntidad(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new UsuarioNoEncontradoException(id));
    }

    private Usuario buscarPorCorreo(String correo) {
        return usuarios.findByCorreoIgnoreCase(normalizar(correo))
                .orElseThrow(() -> new UsuarioNoEncontradoException(correo));
    }

    private void autorizar(Usuario usuario, String correo, boolean administrador) {
        if (!administrador && !usuario.getCorreo().equalsIgnoreCase(correo)) {
            throw new UsuarioNoEncontradoException(usuario.getId());
        }
    }

    private void aplicarPerfil(Usuario usuario, PerfilRequest request) {
        usuario.setNombre(request.nombre().trim());
        usuario.setTelefono(limpiar(request.telefono()));
        usuario.setDireccion(limpiar(request.direccion()));
    }

    private UsuarioResponse respuesta(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getCorreo(),
                usuario.getNombre(),
                usuario.getTelefono(),
                usuario.getDireccion(),
                usuario.getRol());
    }

    private String normalizarRol(String rol) {
        String valor = rol.trim().toUpperCase(Locale.ROOT);
        if (!ROLES.contains(valor)) {
            throw new IllegalArgumentException("Rol no válido: " + rol);
        }
        return valor;
    }

    private String normalizar(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private String limpiar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
