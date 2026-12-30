package tn.fixigo.availabilityservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.fixigo.availabilityservice.entities.AvailabilitySlot;
import tn.fixigo.availabilityservice.exceptions.GlobalExceptionHandler.*;
import tn.fixigo.availabilityservice.repositories.AvailabilitySlotRepository;

import java.net.URI;
import org.springframework.security.core.Authentication;
import tn.fixigo.availabilityservice.services.NotificationAccess;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/slots")
@RequiredArgsConstructor
@Tag(name = "Availability Slots", description = "Calendrier des creneaux artisans et blocage (MongoDB)")
public class SlotController {

    private final AvailabilitySlotRepository repo;
    private final MongoTemplate mongo;
    private final NotificationAccess access;

    private void checkOwner(Authentication auth, String professionalId, boolean creating) {
        if (access.hasRole(auth, "ADMIN")) return;
        var profile = access.professional(auth)
                .filter(p -> p.id().toString().equals(professionalId))
                .orElseThrow(() -> new ForbiddenException("Vous pouvez uniquement gérer vos propres créneaux."));
        if (creating && !"APPROVED".equals(profile.status())) {
            throw new ForbiddenException("Votre profil doit être approuvé avant de créer un créneau.");
        }
    }

    public record CreateSlotRequest(@NotBlank String professionalId, @NotNull LocalDate date, @NotNull LocalTime startTime, @NotNull LocalTime endTime) {}

    @PostMapping
    public synchronized ResponseEntity<AvailabilitySlot> create(@Valid @RequestBody CreateSlotRequest r, Authentication auth) {
        checkOwner(auth, r.professionalId().strip(), true);
        if (!r.startTime().isBefore(r.endTime())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La fin doit être après le début.");
        }
        // Serialize the check and insert within this service instance, including booked slots.
        String professional = r.professionalId().strip();
        for (AvailabilitySlot existing : repo.findByProfessionalIdAndDate(professional, r.date())) {
            if (r.startTime().isBefore(existing.getEndTime()) && r.endTime().isAfter(existing.getStartTime())) {
                throw new ConflictException("Ce créneau chevauche celui de " + existing.getStartTime()
                        + " à " + existing.getEndTime() + ".");
            }
        }
        AvailabilitySlot s = AvailabilitySlot.builder()
                .professionalId(professional).date(r.date()).startTime(r.startTime()).endTime(r.endTime())
                .available(true).createdAt(Instant.now()).build();
        s = repo.save(s);
        return ResponseEntity.created(URI.create("/api/slots/" + s.getId())).body(s);
    }

    @GetMapping
    public List<AvailabilitySlot> list(@RequestParam(required = false) String professionalId,
                                       @RequestParam(required = false) LocalDate date,
                                       @RequestParam(required = false, defaultValue = "false") boolean availableOnly) {
        List<AvailabilitySlot> items;
        if (professionalId != null && !professionalId.isBlank() && date != null) items = repo.findByProfessionalIdAndDate(professionalId, date);
        else if (professionalId != null && !professionalId.isBlank()) items = repo.findByProfessionalId(professionalId);
        else if (availableOnly) items = repo.findByAvailableTrue();
        else items = repo.findAll();
        if (availableOnly) items = items.stream().filter(AvailabilitySlot::isAvailable).toList();
        return items;
    }

    @GetMapping("/{id}")
    public AvailabilitySlot get(@PathVariable String id) {
        return repo.findById(id).orElseThrow(() -> new NotFoundException("Creneau introuvable : " + id));
    }

    @RequestMapping(value = "/{id}/block", method = {RequestMethod.PATCH, RequestMethod.POST})
    @Operation(summary = "Bloquer un creneau pour une reservation (appele par booking-service via Feign)")
    public AvailabilitySlot block(@PathVariable String id, @RequestParam String bookingId) {
        Query free = Query.query(Criteria.where("id").is(id).and("available").is(true));
        Update reserve = new Update().set("available", false).set("bookingId", bookingId);
        AvailabilitySlot slot = mongo.findAndModify(free, reserve,
                FindAndModifyOptions.options().returnNew(true), AvailabilitySlot.class);
        if (slot == null) throw new ConflictException("Créneau indisponible.");
        return slot;
    }

    @RequestMapping(value = "/{id}/release", method = {RequestMethod.PATCH, RequestMethod.POST})
    @Operation(summary = "Liberer un creneau annule")
    public AvailabilitySlot release(@PathVariable String id) {
        AvailabilitySlot s = repo.findById(id).orElseThrow(() -> new NotFoundException("Creneau introuvable : " + id));
        s.setAvailable(true);
        s.setBookingId(null);
        return repo.save(s);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id, Authentication auth) {
        AvailabilitySlot s = repo.findById(id).orElseThrow(() -> new NotFoundException("Creneau introuvable : " + id));
        checkOwner(auth, s.getProfessionalId(), false);
        if (!s.isAvailable()) throw new ConflictException("Ce créneau est réservé.");
        repo.delete(s);
    }
}
