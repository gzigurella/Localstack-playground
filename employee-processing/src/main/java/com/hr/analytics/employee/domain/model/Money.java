package com.hr.analytics.employee.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

/**
 * Value Object representing monetary amounts.
 * 
 * <p>This is an immutable value object that encapsulates monetary values with
 * proper currency handling. It uses BigDecimal for precise financial calculations
 * and follows best practices for money handling in domain models.</p>
 * 
 * <p>Invariants:</p>
 * <ul>
 *   <li>Amount must not be null</li>
 *   <li>Currency must not be null</li>
 *   <li>Amount must be non-negative (zero or positive)</li>
 * </ul>
 */
public final class Money {
    
    private final BigDecimal amount;
    private final Currency currency;
    
    /**
     * Private constructor - use factory methods.
     * 
     * @param amount the monetary amount
     * @param currency the currency
     */
    private Money(BigDecimal amount, Currency currency) {
        Objects.requireNonNull(amount, "Amount cannot be null");
        Objects.requireNonNull(currency, "Currency cannot be null");
        
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                "Amount must be non-negative, but was: " + amount);
        }
        
        this.amount = amount.setScale(currency.getDefaultFractionDigits(), RoundingMode.HALF_UP);
        this.currency = currency;
    }
    
    /**
     * Creates a Money instance with the specified amount and currency.
     * 
     * @param amount the monetary amount
     * @param currency the currency
     * @return a new Money instance
     * @throws NullPointerException if amount or currency is null
     * @throws IllegalArgumentException if amount is negative
     */
    public static Money of(BigDecimal amount, Currency currency) {
        return new Money(amount, currency);
    }
    
    /**
     * Creates a Money instance with the specified amount and currency code.
     * 
     * @param amount the monetary amount
     * @param currencyCode the ISO 4217 currency code (e.g., "USD", "EUR")
     * @return a new Money instance
     * @throws NullPointerException if amount or currencyCode is null
     * @throws IllegalArgumentException if amount is negative or currency code is invalid
     */
    public static Money of(BigDecimal amount, String currencyCode) {
        Objects.requireNonNull(currencyCode, "Currency code cannot be null");
        return new Money(amount, Currency.getInstance(currencyCode));
    }
    
    /**
     * Creates a Money instance with the specified amount in USD.
     * 
     * @param amount the monetary amount in USD
     * @return a new Money instance
     * @throws NullPointerException if amount is null
     * @throws IllegalArgumentException if amount is negative
     */
    public static Money ofUSD(BigDecimal amount) {
        return of(amount, "USD");
    }
    
    /**
     * Creates a Money instance with the specified amount in EUR.
     * 
     * @param amount the monetary amount in EUR
     * @return a new Money instance
     * @throws NullPointerException if amount is null
     * @throws IllegalArgumentException if amount is negative
     */
    public static Money ofEUR(BigDecimal amount) {
        return of(amount, "EUR");
    }
    
    /**
     * Creates a zero Money instance with the specified currency.
     * 
     * @param currency the currency
     * @return a new Money instance with zero amount
     */
    public static Money zero(Currency currency) {
        return new Money(BigDecimal.ZERO, currency);
    }
    
    /**
     * Creates a zero Money instance with USD currency.
     * 
     * @return a new Money instance with zero amount in USD
     */
    public static Money zeroUSD() {
        return zero(Currency.getInstance("USD"));
    }
    
    /**
     * Returns the monetary amount.
     * 
     * @return the amount as BigDecimal
     */
    public BigDecimal getAmount() {
        return amount;
    }
    
    /**
     * Returns the currency.
     * 
     * @return the currency
     */
    public Currency getCurrency() {
        return currency;
    }
    
    /**
     * Returns the currency code.
     * 
     * @return the ISO 4217 currency code
     */
    public String getCurrencyCode() {
        return currency.getCurrencyCode();
    }
    
    /**
     * Checks if this Money is greater than another Money.
     * 
     * @param other the other Money to compare
     * @return true if this Money is greater
     * @throws NullPointerException if other is null
     * @throws IllegalArgumentException if currencies don't match
     */
    public boolean isGreaterThan(Money other) {
        validateSameCurrency(other);
        return this.amount.compareTo(other.amount) > 0;
    }
    
    /**
     * Checks if this Money is less than another Money.
     * 
     * @param other the other Money to compare
     * @return true if this Money is less
     * @throws NullPointerException if other is null
     * @throws IllegalArgumentException if currencies don't match
     */
    public boolean isLessThan(Money other) {
        validateSameCurrency(other);
        return this.amount.compareTo(other.amount) < 0;
    }
    
    /**
     * Checks if this Money is greater than or equal to another Money.
     * 
     * @param other the other Money to compare
     * @return true if this Money is greater or equal
     * @throws NullPointerException if other is null
     * @throws IllegalArgumentException if currencies don't match
     */
    public boolean isGreaterThanOrEqual(Money other) {
        validateSameCurrency(other);
        return this.amount.compareTo(other.amount) >= 0;
    }
    
    /**
     * Checks if this Money equals zero.
     * 
     * @return true if amount is zero
     */
    public boolean isZero() {
        return amount.compareTo(BigDecimal.ZERO) == 0;
    }
    
    /**
     * Checks if this Money is positive (greater than zero).
     * 
     * @return true if amount is positive
     */
    public boolean isPositive() {
        return amount.compareTo(BigDecimal.ZERO) > 0;
    }
    
    /**
     * Adds another Money to this Money.
     * 
     * @param other the Money to add
     * @return a new Money instance with the sum
     * @throws NullPointerException if other is null
     * @throws IllegalArgumentException if currencies don't match
     */
    public Money add(Money other) {
        validateSameCurrency(other);
        return new Money(this.amount.add(other.amount), this.currency);
    }
    
    /**
     * Subtracts another Money from this Money.
     * 
     * @param other the Money to subtract
     * @return a new Money instance with the difference
     * @throws NullPointerException if other is null
     * @throws IllegalArgumentException if currencies don't match or result would be negative
     */
    public Money subtract(Money other) {
        validateSameCurrency(other);
        BigDecimal result = this.amount.subtract(other.amount);
        if (result.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                "Subtraction would result in negative amount: " + result);
        }
        return new Money(result, this.currency);
    }
    
    /**
     * Multiplies this Money by a factor.
     * 
     * @param factor the multiplication factor
     * @return a new Money instance with the product
     * @throws NullPointerException if factor is null
     * @throws IllegalArgumentException if factor is negative
     */
    public Money multiply(BigDecimal factor) {
        Objects.requireNonNull(factor, "Factor cannot be null");
        if (factor.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                "Factor must be non-negative, but was: " + factor);
        }
        return new Money(this.amount.multiply(factor), this.currency);
    }
    
    /**
     * Calculates the percentage increase from another Money.
     * 
     * @param previous the previous Money amount
     * @return the percentage increase (e.g., 0.15 for 15%)
     * @throws NullPointerException if previous is null
     * @throws IllegalArgumentException if currencies don't match or previous is zero
     */
    public BigDecimal percentageIncreaseFrom(Money previous) {
        validateSameCurrency(previous);
        if (previous.isZero()) {
            throw new IllegalArgumentException("Cannot calculate percentage increase from zero");
        }
        return this.amount.subtract(previous.amount)
            .divide(previous.amount, 4, RoundingMode.HALF_UP);
    }
    
    private void validateSameCurrency(Money other) {
        Objects.requireNonNull(other, "Other money cannot be null");
        if (!this.currency.equals(other.currency)) {
            throw new IllegalArgumentException(
                "Cannot operate on Money with different currencies: " +
                this.currency.getCurrencyCode() + " vs " + other.currency.getCurrencyCode());
        }
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Money money = (Money) o;
        return Objects.equals(amount, money.amount) && 
               Objects.equals(currency, money.currency);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(amount, currency);
    }
    
    @Override
    public String toString() {
        return String.format("%s %s", currency.getCurrencyCode(), amount);
    }
}
