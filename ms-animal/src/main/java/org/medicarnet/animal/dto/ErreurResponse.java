package org.medicarnet.animal.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Format d'erreur commun a tous les microservices. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ErreurResponse {

    private LocalDateTime timestamp;
    private int status;
    private String error;
    private String message;
}
