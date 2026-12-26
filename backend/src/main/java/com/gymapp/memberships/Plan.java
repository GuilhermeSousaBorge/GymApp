package com.gymapp.memberships;

import com.gymapp.shared.domain.Money;
import com.gymapp.shared.error.InvalidDataException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.ZonedDateTime;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "plans")
public class Plan {

    @Id
    private UUID id;

    @Column(length = 80, nullable = false)
    private String name;

    @Column(nullable = false, name = "price_cents")
    private Money price;

    @Column(nullable = false)
    private int periodMonths;

    @Column(nullable = false)
    private boolean active;

    @CreationTimestamp
    private ZonedDateTime createdAt;

    @UpdateTimestamp
    private ZonedDateTime updatedAt;

    protected Plan(){}

    private Plan(String name, Money price, int period){
        validate(name, price, period);

        this.id = UUID.randomUUID();
        this.name = name.trim();
        this.price = price;
        this.periodMonths = period;
        this.active = true;
    }

    public static Plan create(String name, Money price, int period){
        return new Plan(name, price, period);
    }

    public void update(String name, Money price, int period){
        validate(name, price, period);

        this.name = name.trim();
        this.price = price;
        this.periodMonths = period;
    }

    public void deactivate(){
        if(this.active) this.active = false;
    }

    public void activate(){
        if(!this.active) this.active = true;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Money getPrice() {
        return price;
    }

    public int getPeriodMonths() {
        return periodMonths;
    }

    public boolean isActive() {
        return active;
    }

    public ZonedDateTime getCreatedAt() {
        return createdAt;
    }

    public ZonedDateTime getUpdatedAt() {
        return updatedAt;
    }

    private void validate(String name, Money price, int period){
        if(name == null || name.trim().isBlank() || name.trim().length() > 80) throw new InvalidDataException("O nome não pode ser vazio", "INVALID_PLAN_NAME");
        if(price == null || price.cents() <= 0) throw new InvalidDataException("O preço não pode ser vazio", "INVALID_PLAN_PRICE");
        if(!Set.of(1, 3, 12).contains(period)) throw new InvalidDataException("O periodo deve ser 1, 3 ou 12", "INVALID_PLAN_PERIOD");
    }
}
