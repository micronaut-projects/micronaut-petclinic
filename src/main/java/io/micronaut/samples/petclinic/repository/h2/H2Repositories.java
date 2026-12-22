package io.micronaut.samples.petclinic.repository.h2;

import io.micronaut.context.annotation.Requires;
import io.micronaut.data.annotation.Query;
import io.micronaut.data.jdbc.annotation.JdbcRepository;
import io.micronaut.data.model.query.builder.sql.Dialect;
import io.micronaut.samples.petclinic.model.Appointment;
import io.micronaut.samples.petclinic.model.Pet;
import io.micronaut.samples.petclinic.model.Visit;
import io.micronaut.samples.petclinic.repository.AppointmentRepository;
import io.micronaut.samples.petclinic.repository.ClinicRepository;
import io.micronaut.samples.petclinic.repository.ClinicServiceOfferingRepository;
import io.micronaut.samples.petclinic.repository.OwnerRepository;
import io.micronaut.samples.petclinic.repository.PetRepository;
import io.micronaut.samples.petclinic.repository.PetTypeRepository;
import io.micronaut.samples.petclinic.repository.SpecialityRepository;
import io.micronaut.samples.petclinic.repository.VetRepository;
import io.micronaut.samples.petclinic.repository.VisitRepository;
import org.jspecify.annotations.NonNull;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * H2-backed Micronaut Data repository beans used when no external database environment is active.
 */
public final class H2Repositories {
    private H2Repositories() {
    }

    /**
     * H2 owner repository bean.
     */
    @Requires(notEnv = {"mysql", "postgres", "oracle", "oracle-deepsec"})
    @JdbcRepository(dialect = Dialect.H2)
    public interface H2OwnerRepository extends OwnerRepository {
    }

    /**
     * H2 pet repository bean.
     */
    @Requires(notEnv = {"mysql", "postgres", "oracle", "oracle-deepsec"})
    @JdbcRepository(dialect = Dialect.H2)
    public interface H2PetRepository extends PetRepository {
        /**
         * Finds pets for an owner using H2 SQL.
         *
         * @param ownerId the owner id
         * @return pets belonging to the owner
         */
        @Override
        @Query(value = "SELECT p.* FROM PETS p WHERE p.OWNER_ID = :ownerId ORDER BY p.NAME", nativeQuery = true)
        Collection<Pet> findByOwnerId(Integer ownerId);

        /**
         * Finds pets for owners using H2 SQL.
         *
         * @param ownerIds owner ids to match
         * @return pets belonging to the supplied owners
         */
        @Override
        @Query(value = "SELECT p.* FROM PETS p WHERE p.OWNER_ID IN (:ownerIds) ORDER BY p.OWNER_ID, p.NAME", nativeQuery = true)
        List<Pet> findByOwnerIdIn(List<Integer> ownerIds);
    }

    /**
     * H2 pet type repository bean.
     */
    @Requires(notEnv = {"mysql", "postgres", "oracle", "oracle-deepsec"})
    @JdbcRepository(dialect = Dialect.H2)
    public interface H2PetTypeRepository extends PetTypeRepository {
    }

    /**
     * H2 speciality repository bean.
     */
    @Requires(notEnv = {"mysql", "postgres", "oracle", "oracle-deepsec"})
    @JdbcRepository(dialect = Dialect.H2)
    public interface H2SpecialityRepository extends SpecialityRepository {
    }

    /**
     * H2 vet repository bean.
     */
    @Requires(notEnv = {"mysql", "postgres", "oracle", "oracle-deepsec"})
    @JdbcRepository(dialect = Dialect.H2)
    public interface H2VetRepository extends VetRepository {
    }

    /**
     * H2 visit repository bean.
     */
    @Requires(notEnv = {"mysql", "postgres", "oracle", "oracle-deepsec"})
    @JdbcRepository(dialect = Dialect.H2)
    public interface H2VisitRepository extends VisitRepository {
        /**
         * Finds visits for a pet using H2 SQL.
         *
         * @param petId the pet id
         * @return visits for the pet
         */
        @Override
        @Query(value = "SELECT v.* FROM VISITS v WHERE v.PET_ID = :petId ORDER BY v.VISIT_DATE DESC", nativeQuery = true)
        Collection<Visit> findByPetId(Integer petId);

        @Override
        @Query(value = "SELECT v.* FROM VISITS v WHERE v.VISIT_DATE = :date ORDER BY v.PET_ID, v.id", nativeQuery = true)
        Collection<Visit> findByDate(LocalDate date);
        /**
         * Finds visits for a pet using H2 SQL.
         *
         * @param petName the pet name
         * @return visits for the pet
         */
        @Override
        @Query(value = "SELECT v.* FROM VISITS v LEFT JOIN PETS p ON v.PET_ID = p.ID WHERE p.NAME = :petName  ORDER BY v.VISIT_DATE DESC", nativeQuery = true)
        Collection<Visit> findByPetName(String petName);
    }

    @Requires(notEnv = {"mysql", "postgres", "oracle", "oracle-deepsec"})
    @JdbcRepository(dialect = Dialect.H2)
    public interface H2ClinicRepository extends ClinicRepository {
    }

    /**
     * H2 appointment repository used by the transaction-priority showcase.
     */
    @Requires(notEnv = {"mysql", "postgres", "oracle"})
    @JdbcRepository(dialect = Dialect.H2)
    public interface H2AppointmentRepository extends AppointmentRepository {
        /** Waits up to ten seconds to acquire the row lock, not to hold it. */
        @NonNull
        @Override
        @Query(value = "SELECT a.* FROM APPOINTMENTS a WHERE a.ID = :appointmentId FOR UPDATE WAIT 10", nativeQuery = true)
        Optional<Appointment> findByIdForUpdate(Integer appointmentId);

        @Override
        @Query(value = "SELECT a.* FROM APPOINTMENTS a WHERE STATUS = 'AVAILABLE' AND SCENARIO = :scenario ORDER BY DISPLAY_ORDER, ID", nativeQuery = true)
        List<Appointment> findAvailableAppointments(Appointment.Scenario scenario);

        @NonNull
        @Override
        @Query(value = "SELECT a.* FROM APPOINTMENTS a WHERE a.ID = :appointmentId AND a.SCENARIO = :scenario FOR UPDATE WAIT 10", nativeQuery = true)
        Optional<Appointment> findByIdAndScenarioForUpdate(Integer appointmentId, Appointment.Scenario scenario);
    }

    /**
     * H2 clinic service offering repository bean.
     */
    @Requires(notEnv = {"mysql", "postgres", "oracle"})
    @JdbcRepository(dialect = Dialect.H2)
    public interface H2ClinicServiceOfferingRepository extends ClinicServiceOfferingRepository {
    }
}
