package tn.fixigo.reviewservice.entities;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "reviews")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Review {
    @Id
    private UUID id;

    @org.springframework.data.mongodb.core.index.Indexed(unique = true)
    private UUID bookingId;

    private String clientId;

    private UUID professionalId;

    private Integer rating;

    private String comment;

    private Instant createdAt;
}
