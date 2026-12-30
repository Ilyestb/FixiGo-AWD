package tn.fixigo.reviewservice.entities;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import lombok.*;
import tn.fixigo.reviewservice.enums.ComplaintStatus;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "complaints")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Complaint {
    @Id
    private UUID id;

    private UUID bookingId;

    private String clientId;

    private String subject;

    private String description;

    private ComplaintStatus status;

    private String resolutionNote;
    private Instant createdAt;
    private Instant updatedAt;
}
