package kz.kyzuzatu.repo;

import kz.kyzuzatu.domain.RentalOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface OrderRepository extends JpaRepository<RentalOrder, Long> {
    List<RentalOrder> findAllByOrderByIdAsc();

    List<RentalOrder> findByUser_IdOrderByIdAsc(Long userId);

    /** Активные аренды всех платьев — занятые даты для календаря */
    @Query("select o from RentalOrder o where o.type = 'rent' and o.status <> 'cancelled'")
    List<RentalOrder> findActiveRentals();

    /** Активные аренды одного платья — для проверки конфликта дат */
    @Query("select o from RentalOrder o where o.item.id = :itemId and o.type = 'rent' and o.status <> 'cancelled'")
    List<RentalOrder> findActiveRentalsOfItem(@Param("itemId") Long itemId);

    @Query("select count(o) from RentalOrder o where o.item.id = :itemId and o.id <> :orderId and o.status <> 'cancelled'")
    long countOtherActive(@Param("itemId") Long itemId, @Param("orderId") Long orderId);

    @Query("select count(o) from RentalOrder o where o.item.id = :itemId")
    long countByItem(@Param("itemId") Long itemId);

    /** Подтверждённые аренды, у которых возврат в указанный день и напоминание ещё не отправлено */
    @Query("select o from RentalOrder o where o.type = 'rent' and o.status = 'confirmed' and o.endDate = :day and o.reminderSent = false")
    List<RentalOrder> findReturnsWithoutReminder(@Param("day") LocalDate day);

    @Modifying
    @Query("delete from RentalOrder o where o.item.id = :itemId")
    int deleteByItemId(@Param("itemId") Long itemId);
}
