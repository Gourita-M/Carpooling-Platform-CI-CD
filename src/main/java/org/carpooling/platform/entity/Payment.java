package org.carpooling.platform.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.carpooling.platform.enums.PaymentMode;
import org.carpooling.platform.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "paiements",
        uniqueConstraints = @UniqueConstraint(
                columnNames = "reservation_id"
        )
)
@Getter
@Setter
@NoArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Column(name = "reservation_id", nullable = false)
    private Long reservationId;

    @Column(nullable = false)
    private Long passagerId;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal montant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMode mode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus statut;

    @Column(length = 4)
    private String numeroCarteDerniers4;

    @Column(nullable = false)
    private LocalDateTime datePaiement;

    private LocalDateTime dateRemboursement;
}
