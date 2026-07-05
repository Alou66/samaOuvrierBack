package sn.samaouvrier.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "metiers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Metier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;
}
