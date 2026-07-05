package sn.samaouvrier.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.admin")
public class AdminSeederProperties {

    private String nom = "Administrateur";
    private String email = "admin@samaouvrier.sn";
    private String password;
    private String telephone;
    private String ville;
}
