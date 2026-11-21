package kz.kyzuzatu.repo;

import kz.kyzuzatu.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    @Modifying
    @Query("delete from Payment p where p.order.id in (select o.id from RentalOrder o where o.item.id = :itemId)")
    int deleteByItemId(@Param("itemId") Long itemId);
}
