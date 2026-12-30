package tn.fixigo.catalogueservice.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import tn.fixigo.catalogueservice.entities.Category;
import tn.fixigo.catalogueservice.entities.Professional;
import tn.fixigo.catalogueservice.entities.ServiceOffer;
import tn.fixigo.catalogueservice.repositories.CategoryRepository;
import tn.fixigo.catalogueservice.repositories.ProfessionalRepository;
import tn.fixigo.catalogueservice.repositories.ServiceOfferRepository;

import java.math.BigDecimal;

@Component
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "fixigo.seed", matchIfMissing = true)
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final CategoryRepository categories;
    private final ProfessionalRepository professionals;
    private final ServiceOfferRepository offers;

    @Override
    public void run(String... args) {
        if (categories.count() == 0) seed();
        linkKeycloakAccounts();
    }

    private void seed() {
        Category plomb = categories.save(Category.builder().name("Plomberie").description("Fuites, installations sanitaires").build());
        Category elec = categories.save(Category.builder().name("Électricité").description("Dépannage et installation électrique").build());
        Category menage = categories.save(Category.builder().name("Ménage").description("Nettoyage à domicile").build());
        Category clim = categories.save(Category.builder().name("Climatisation").description("Installation et entretien de climatiseurs").build());

        Professional p1 = professionals.save(Professional.builder().name("Karim Plombier").city("Tunis").status("APPROVED").phone("20000001").build());
        Professional p2 = professionals.save(Professional.builder().name("Sami Électricien").city("Ariana").status("APPROVED").phone("20000002").build());
        Professional p3 = professionals.save(Professional.builder().name("Leila Ménage").city("Tunis").status("APPROVED").phone("20000003").build());
        Professional p4 = professionals.save(Professional.builder().name("Nour Clim").city("Sousse").status("PENDING").phone("20000004").build());

        offers.save(offer("Réparation fuite d'eau", "45.00", 60, p1, plomb));
        offers.save(offer("Installation chauffe-eau", "120.00", 180, p1, plomb));
        offers.save(offer("Dépannage électrique urgent", "60.00", 60, p2, elec));
        offers.save(offer("Installation tableau électrique", "250.00", 300, p2, elec));
        offers.save(offer("Ménage complet appartement", "35.00", 120, p3, menage));
        offers.save(offer("Entretien climatiseur", "50.00", 90, p4, clim));
    }

    private void linkKeycloakAccounts() {
        var accounts = java.util.Map.of(
                "Karim Plombier", "artisan1",
                "Sami Électricien", "artisan2",
                "Leila Ménage", "artisan3",
                "Nour Clim", "artisan4");
        professionals.findAll().forEach(p -> {
            String username = accounts.get(p.getName());
            if (username != null && (p.getUsername() == null || p.getUsername().isBlank())
                    && professionals.findByUsernameIgnoreCase(username).isEmpty()) {
                p.setUsername(username);
                if (p.getEmail() == null || p.getEmail().isBlank()) p.setEmail(username + "@fixigo.tn");
                professionals.save(p);
            }
        });
    }

    private ServiceOffer offer(String title, String price, int minutes, Professional p, Category c) {
        return ServiceOffer.builder().title(title).price(new BigDecimal(price)).durationMinutes(minutes)
                .description(title + " - " + c.getName()).active(true).professional(p).category(c).build();
    }
}
