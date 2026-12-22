package io.micronaut.samples.petclinic.repository.mysql;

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
 * MySQL-backed Micronaut Data repository beans active in the {@code mysql} environment.
 */
public final class MySqlRepositories {
    private MySqlRepositories() {
    }

    /**
     * MySQL owner repository bean.
     */
    @Requires(env = "mysql")
    @JdbcRepository(dialect = Dialect.MYSQL)
    public interface MySqlOwnerRepository extends OwnerRepository {
    }

    /**
     * MySQL pet repository bean.
     */
    @Requires(env = "mysql")
    @JdbcRepository(dialect = Dialect.MYSQL)
    public interface MySqlPetRepository extends PetRepository {
        /**
         * Finds pets for an owner using MySQL SQL.
         *
         * @param ownerId the owner id
         * @return pets belonging to the owner
         */
        @Override
        @Query(value = "SELECT p.* FROM PETS p WHERE p.OWNER_ID = :ownerId ORDER BY p.NAME", nativeQuery = true)
        Collection<Pet> findByOwnerId(Integer ownerId);

        /**
         * Finds pets for owners using MySQL SQL.
         *
         * @param ownerIds owner ids to match
         * @return pets belonging to the supplied owners
         */
        @Override
        @Query(value = "SELECT p.* FROM PETS p WHERE p.OWNER_ID IN (:ownerIds) ORDER BY p.OWNER_ID, p.NAME", nativeQuery = true)
        List<Pet> findByOwnerIdIn(List<Integer> ownerIds);
    }

    /**
     * MySQL pet type repository bean.
     */
    @Requires(env = "mysql")
    @JdbcRepository(dialect = Dialect.MYSQL)
    public interface MySqlPetTypeRepository extends PetTypeRepository {
    }

    /**
     * MySQL speciality repository bean.
     */
    @Requires(env = "mysql")
    @JdbcRepository(dialect = Dialect.MYSQL)
    public interface MySqlSpecialityRepository extends SpecialityRepository {
    }

    /**
     * MySQL vet repository bean.
     */
    @Requires(env = "mysql")
    @JdbcRepository(dialect = Dialect.MYSQL)
    public interface MySqlVetRepository extends VetRepository {
    }

    /**
     * MySQL visit repository bean.
     */
    @Requires(env = "mysql")
    @JdbcRepository(dialect = Dialect.MYSQL)
    public interface MySqlVisitRepository extends VisitRepository {
        /**
         * Finds visits for a pet using MySQL SQL.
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
    }

        /**
         * Finds visits for a pet using Oracle SQL.
         *
         * @param petName the pet name
         * @return visits for the pet
         */
        @Override
        @Query(value = "SELECT v.* FROM VISITS v LEFT JOIN PETS p ON v.PET_ID = p.ID WHERE p.NAME = :petName  ORDER BY v.VISIT_DATE DESC", nativeQuery = true)
        Collection<Visit> findByPetName(String petName);
    }

    @Requires(env = "mysql")
    @JdbcRepository(dialect = Dialect.MYSQL)
    public interface MySqlClinicRepository extends ClinicRepository {

    }

    /**
     * Mysql appointment repository used by the transaction-priority showcase.
     */
    @Requires(env = {"mysql"})
    @JdbcRepository(dialect = Dialect.MYSQL)
    public interface MysqlAppointmentRepository extends AppointmentRepository {

        /** Acquires the row lock using this database's configured lock timeout. */
        @NonNull
        @Override
        @Query(value = "SELECT a.* FROM APPOINTMENTS a WHERE a.ID = :appointmentId FOR UPDATE", nativeQuery = true)
        Optional<Appointment> findByIdForUpdate(Integer appointmentId);

        @Override
        @Query(value = "SELECT a.* FROM APPOINTMENTS a WHERE STATUS = 'AVAILABLE' AND SCENARIO = :scenario ORDER BY DISPLAY_ORDER, ID", nativeQuery = true)
        List<Appointment> findAvailableAppointments(Appointment.Scenario scenario);

        @NonNull
        @Override
        @Query(value = "SELECT a.* FROM APPOINTMENTS a WHERE a.ID = :appointmentId AND a.SCENARIO = :scenario FOR UPDATE", nativeQuery = true)
        Optional<Appointment> findByIdAndScenarioForUpdate(Integer appointmentId, Appointment.Scenario scenario);

    }

    /**
     * MySQL clinic service offering repository bean.
     */
    @Requires(env = "mysql")
    @JdbcRepository(dialect = Dialect.MYSQL)
    public interface MySqlClinicServiceOfferingRepository extends ClinicServiceOfferingRepository {
    }
}
