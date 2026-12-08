package tn.esprit.autoloc.scheduler;

import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.domain.enums.StatutReservation;
import tn.esprit.autoloc.domain.enums.StatutVehicule;
import tn.esprit.autoloc.repository.IReservationRepository;
import tn.esprit.autoloc.repository.IVehiculeRepository;

@Component
@RequiredArgsConstructor
@Slf4j
public class VehiculeReleaseScheduler {

    private final IVehiculeRepository vehiculeRepository;
    private final IReservationRepository reservationRepository;

    @Scheduled(cron = "0 0 1 * * *")
    @Transactional
    public void libererVehicules() {

        LocalDate aujourdhui = LocalDate.now();

        List<Vehicule> vehicules =
                vehiculeRepository.trouverVehiculesAReleaser(aujourdhui);

        int vehiculesLiberes = 0;

        for (Vehicule vehicule : vehicules) {

            List<Reservation> reservations =
                    reservationRepository.findByVehicule_IdVehiculeAndStatutNot(
                            vehicule.getIdVehicule(), StatutReservation.ANNULEE
                    );

            for (Reservation r : reservations) {
                if (r.getStatut() == StatutReservation.CONFIRMEE
                        && r.getDateFin().isBefore(aujourdhui)) {
                    r.setStatut(StatutReservation.TERMINEE);
                    reservationRepository.save(r);
                }
            }

            boolean autreReservationActive = reservations.stream()
                    .anyMatch(r -> r.getStatut() == StatutReservation.CONFIRMEE);

            if (!autreReservationActive) {
                vehicule.setStatut(StatutVehicule.DISPONIBLE);
                vehiculeRepository.save(vehicule);
                vehiculesLiberes++;

                log.info("[SCHEDULER] Vehicule {} libere",
                        vehicule.getImmatriculation());
            }
        }

        log.info("[SCHEDULER] {} vehicule(s) libere(s)",
                vehiculesLiberes);
    }
}
