
package com.smartgrievance.smart_grievance;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GrievanceController {

    private final GrievanceRepository grievanceRepository;

    public GrievanceController(
            GrievanceRepository grievanceRepository) {

        this.grievanceRepository = grievanceRepository;
    }

    // =====================================================
    // SEARCH GRIEVANCES
    // =====================================================

    @GetMapping("/grievances/search")
    public List<Grievance> searchGrievances(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String grievance,
            @RequestParam(required = false) String status) {

        List<Grievance> grievances =
                grievanceRepository.findAll();

        return grievances.stream()

                .filter(g -> name == null
                        || name.isBlank()
                        || (g.getName() != null
                        && g.getName().toLowerCase()
                        .contains(name.toLowerCase())))

                .filter(g -> location == null
                        || location.isBlank()
                        || (g.getLocation() != null
                        && g.getLocation().toLowerCase()
                        .contains(location.toLowerCase())))

                .filter(g -> grievance == null
                        || grievance.isBlank()
                        || (g.getGrievance() != null
                        && g.getGrievance().toLowerCase()
                        .contains(grievance.toLowerCase())))

                .filter(g -> status == null
                        || status.isBlank()
                        || status.equalsIgnoreCase("All")
                        || (g.getStatus() != null
                        && g.getStatus().equalsIgnoreCase(status)))

                .toList();
    }


    // =====================================================
    // TEST SLA ESCALATION
    // =====================================================

    @GetMapping("/test/escalate/{id}")
    public String forceSlaBreach(
            @PathVariable Integer id) {

        Grievance grievance =
                grievanceRepository.findById(id)
                        .orElse(null);

        if (grievance == null) {

            return "Grievance not found";
        }

        grievance.setSlaDeadline(
                LocalDateTime.now().minusHours(1)
        );

        grievanceRepository.save(grievance);

        return "SLA deadline expired for grievance ID: " + id;
    }

}
