package com.homeappliancestore.users_service.service;

import com.homeappliancestore.users_service.dto.AuthResponse;
import com.homeappliancestore.users_service.dto.LoginRequest;
import com.homeappliancestore.users_service.dto.RegisterRequest;
import com.homeappliancestore.users_service.exception.InvalidOperationException;
import com.homeappliancestore.users_service.exception.NotFoundException;
import com.homeappliancestore.users_service.model.Role;
import com.homeappliancestore.users_service.model.RoleEnum;
import com.homeappliancestore.users_service.model.User;
import com.homeappliancestore.users_service.repository.IRoleRepository;
import com.homeappliancestore.users_service.repository.IUserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService implements IUserService {

    private final AuthenticationManager authenticationManager;
    private final IUserRepository userRepository;
    private final IRoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    // Genera el JWT con los datos del usuario autenticado o recién registrado.
    private final JwtService jwtService;

    public UserService(AuthenticationManager authenticationManager, IUserRepository userRepository,
                       IRoleRepository roleRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Override
    public AuthResponse register(RegisterRequest request) {
        // No permitimos registrar dos veces el mismo email.
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new InvalidOperationException("Ya existe un usuario registrado con el email: " + request.getEmail());
        }

        // Todo usuario nuevo recibe el rol ROLE_USER, nunca un rol desde el request.
        Role role = roleRepository.findByName(RoleEnum.ROLE_USER)
                .orElseThrow(() -> new NotFoundException("Rol no encontrado: " + RoleEnum.ROLE_USER));

        // Guardamos el password hasheado, nunca en texto plano.
        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .enabled(true)
                .role(role)
                .build();

        User saved = userRepository.save(user);

        // Auto-login: devolvemos el JWT para que el cliente quede autenticado al registrarse.
        return AuthResponse.builder()
                .token(jwtService.generateToken(saved.getEmail(), saved.getRole().getName().name()))
                .build();
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        // El AuthenticationManager delega en MyUserDetailService + PasswordEncoder:
        // busca el usuario en la BD, valida el password y que esté habilitado.
        // Si algo falla lanza AuthenticationException antes de llegar a generar el token.
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        // Leemos el usuario para obtener email y rol y armar los claims del token.
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new NotFoundException("Usuario no encontrado con email: " + request.getEmail()));

        return AuthResponse.builder()
                .token(jwtService.generateToken(user.getEmail(), user.getRole().getName().name()))
                .build();
    }
}
