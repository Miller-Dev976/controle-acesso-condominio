package condominio.config;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final JdbcTemplate jdbc;

    public UsuarioDetailsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        List<UserDetails> lista = jdbc.query(
            "SELECT email, senha_hash, perfil, ativo FROM usuario WHERE email = ?",
            (rs, i) -> User.withUsername(rs.getString("email"))
                    .password(rs.getString("senha_hash"))
                    .roles(rs.getString("perfil"))          // ROLE_MORADOR / ROLE_PORTEIRO / ROLE_SINDICO
                    .disabled(!rs.getBoolean("ativo"))
                    .build(),
            email);
        if (lista.isEmpty()) {
            throw new UsernameNotFoundException("Usuário não encontrado.");
        }
        return lista.get(0);
    }
}
