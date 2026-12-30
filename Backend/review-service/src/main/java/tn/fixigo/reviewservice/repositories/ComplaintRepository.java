package tn.fixigo.reviewservice.repositories;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.fixigo.reviewservice.entities.Complaint;
import tn.fixigo.reviewservice.enums.ComplaintStatus;

import java.util.List;
import java.util.UUID;

public interface ComplaintRepository extends MongoRepository<Complaint, UUID> {
    List<Complaint> findByStatusOrderByCreatedAtDesc(ComplaintStatus status);
    List<Complaint> findByClientIdOrderByCreatedAtDesc(String clientId);
}
