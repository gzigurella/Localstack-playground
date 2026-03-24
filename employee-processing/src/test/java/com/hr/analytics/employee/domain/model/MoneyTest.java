package com.hr.analytics.employee.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Currency;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Money Value Object Tests")
class MoneyTest {

    private static final Currency USD = Currency.getInstance("USD");
    private static final Currency EUR = Currency.getInstance("EUR");

    @Nested
    @DisplayName("Money Creation")
    class MoneyCreation {

        @Test
        @DisplayName("Should create money with valid amount and currency")
        void shouldCreateMoneyWithValidAmountAndCurrency() {
            BigDecimal amount = new BigDecimal("100.50");
            
            Money money = Money.of(amount, USD);
            
            assertEquals(new BigDecimal("100.50"), money.getAmount());
            assertEquals(USD, money.getCurrency());
            assertEquals("USD", money.getCurrencyCode());
        }

        @Test
        @DisplayName("Should create USD using convenience method")
        void shouldCreateUSDUsingConvenienceMethod() {
            BigDecimal amount = new BigDecimal("5000.00");
            
            Money money = Money.ofUSD(amount);
            
            assertEquals(new BigDecimal("5000.00"), money.getAmount());
            assertEquals(USD, money.getCurrency());
            assertEquals("USD", money.getCurrencyCode());
        }

        @Test
        @DisplayName("Should create EUR using convenience method")
        void shouldCreateEURUsingConvenienceMethod() {
            BigDecimal amount = new BigDecimal("4500.00");
            
            Money money = Money.ofEUR(amount);
            
            assertEquals(new BigDecimal("4500.00"), money.getAmount());
            assertEquals(EUR, money.getCurrency());
            assertEquals("EUR", money.getCurrencyCode());
        }

        @Test
        @DisplayName("Should create zero money")
        void shouldCreateZeroMoney() {
            Money zeroUSD = Money.zeroUSD();
            Money zeroEUR = Money.zero(EUR);
            
            assertEquals(0, zeroUSD.getAmount().compareTo(BigDecimal.ZERO));
            assertEquals(USD, zeroUSD.getCurrency());
            assertTrue(zeroUSD.isZero());
            
            assertEquals(0, zeroEUR.getAmount().compareTo(BigDecimal.ZERO));
            assertEquals(EUR, zeroEUR.getCurrency());
            assertTrue(zeroEUR.isZero());
        }

        @Test
        @DisplayName("Should throw when amount is negative")
        void shouldThrowWhenAmountIsNegative() {
            BigDecimal negativeAmount = new BigDecimal("-100.00");
            
            IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> Money.of(negativeAmount, USD)
            );
            
            assertTrue(exception.getMessage().contains("non-negative"));
        }

        @Test
        @DisplayName("Should throw when amount is null")
        void shouldThrowWhenAmountIsNull() {
            NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> Money.of(null, USD)
            );
            
            assertEquals("Amount cannot be null", exception.getMessage());
        }

        @Test
        @DisplayName("Should throw when currency code is invalid")
        void shouldThrowWhenCurrencyCodeIsInvalid() {
            IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> Money.of(BigDecimal.TEN, "INVALID")
            );
            
            assertNotNull(exception.getMessage());
        }
    }

    @Nested
    @DisplayName("Money Comparisons")
    class MoneyComparisons {

        @Test
        @DisplayName("Should identify greater than correctly")
        void shouldIdentifyGreaterThanCorrectly() {
            Money larger = Money.ofUSD(new BigDecimal("1000.00"));
            Money smaller = Money.ofUSD(new BigDecimal("500.00"));
            
            assertTrue(larger.isGreaterThan(smaller));
            assertFalse(smaller.isGreaterThan(larger));
        }

        @Test
        @DisplayName("Should identify less than correctly")
        void shouldIdentifyLessThanCorrectly() {
            Money larger = Money.ofUSD(new BigDecimal("1000.00"));
            Money smaller = Money.ofUSD(new BigDecimal("500.00"));
            
            assertTrue(smaller.isLessThan(larger));
            assertFalse(larger.isLessThan(smaller));
        }

        @Test
        @DisplayName("Should identify greater or equal correctly")
        void shouldIdentifyGreaterOrEqualCorrectly() {
            Money larger = Money.ofUSD(new BigDecimal("1000.00"));
            Money equal = Money.ofUSD(new BigDecimal("1000.00"));
            Money smaller = Money.ofUSD(new BigDecimal("500.00"));
            
            assertTrue(larger.isGreaterThanOrEqual(smaller));
            assertTrue(larger.isGreaterThanOrEqual(equal));
            assertFalse(smaller.isGreaterThanOrEqual(larger));
        }

        @Test
        @DisplayName("Should identify equal money correctly")
        void shouldIdentifyEqualMoneyCorrectly() {
            Money money1 = Money.ofUSD(new BigDecimal("1000.00"));
            Money money2 = Money.ofUSD(new BigDecimal("1000.00"));
            
            assertFalse(money1.isGreaterThan(money2));
            assertFalse(money1.isLessThan(money2));
            assertTrue(money1.isGreaterThanOrEqual(money2));
        }

        @Test
        @DisplayName("Should not be equal when amounts differ")
        void shouldNotBeEqualWhenAmountsDiffer() {
            Money money1 = Money.ofUSD(new BigDecimal("1000.00"));
            Money money2 = Money.ofUSD(new BigDecimal("2000.00"));
            
            assertNotEquals(money1, money2);
        }

        @Test
        @DisplayName("Should not be equal when currencies differ")
        void shouldNotBeEqualWhenCurrenciesDiffer() {
            Money usd = Money.ofUSD(new BigDecimal("1000.00"));
            Money eur = Money.ofEUR(new BigDecimal("1000.00"));
            
            assertNotEquals(usd, eur);
        }

        @Test
        @DisplayName("Should throw when comparing different currencies")
        void shouldThrowWhenComparingDifferentCurrencies() {
            Money usd = Money.ofUSD(new BigDecimal("1000.00"));
            Money eur = Money.ofEUR(new BigDecimal("1000.00"));
            
            IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> usd.isGreaterThan(eur)
            );
            
            assertTrue(exception.getMessage().contains("different currencies"));
        }

        @Test
        @DisplayName("Should handle zero in comparisons")
        void shouldHandleZeroInComparisons() {
            Money zero = Money.zeroUSD();
            Money positive = Money.ofUSD(new BigDecimal("100.00"));
            
            assertTrue(positive.isGreaterThan(zero));
            assertTrue(zero.isLessThan(positive));
            assertTrue(zero.isGreaterThanOrEqual(zero));
        }
    }

    @Nested
    @DisplayName("Money Arithmetic")
    class MoneyArithmetic {

        @Test
        @DisplayName("Should add two money amounts correctly")
        void shouldAddTwoMoneyAmountsCorrectly() {
            Money money1 = Money.ofUSD(new BigDecimal("100.00"));
            Money money2 = Money.ofUSD(new BigDecimal("50.00"));
            
            Money result = money1.add(money2);
            
            assertEquals(new BigDecimal("150.00"), result.getAmount());
            assertEquals(USD, result.getCurrency());
        }

        @Test
        @DisplayName("Should subtract money amounts correctly")
        void shouldSubtractMoneyAmountsCorrectly() {
            Money money1 = Money.ofUSD(new BigDecimal("100.00"));
            Money money2 = Money.ofUSD(new BigDecimal("30.00"));
            
            Money result = money1.subtract(money2);
            
            assertEquals(new BigDecimal("70.00"), result.getAmount());
            assertEquals(USD, result.getCurrency());
        }

        @Test
        @DisplayName("Should throw when subtraction results negative")
        void shouldThrowWhenSubtractionResultsNegative() {
            Money money1 = Money.ofUSD(new BigDecimal("50.00"));
            Money money2 = Money.ofUSD(new BigDecimal("100.00"));
            
            IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> money1.subtract(money2)
            );
            
            assertTrue(exception.getMessage().contains("negative"));
        }

        @Test
        @DisplayName("Should multiply money by factor correctly")
        void shouldMultiplyMoneyByFactorCorrectly() {
            Money money = Money.ofUSD(new BigDecimal("100.00"));
            
            Money result = money.multiply(new BigDecimal("2.5"));
            
            assertEquals(new BigDecimal("250.00"), result.getAmount());
        }

        @Test
        @DisplayName("Should throw when multiplying by negative factor")
        void shouldThrowWhenMultiplyingByNegativeFactor() {
            Money money = Money.ofUSD(new BigDecimal("100.00"));
            
            IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> money.multiply(new BigDecimal("-2.0"))
            );
            
            assertTrue(exception.getMessage().contains("non-negative"));
        }

        @Test
        @DisplayName("Should calculate percentage increase correctly")
        void shouldCalculatePercentageIncreaseCorrectly() {
            Money previous = Money.ofUSD(new BigDecimal("100000.00"));
            Money current = Money.ofUSD(new BigDecimal("115000.00"));
            
            BigDecimal percentage = current.percentageIncreaseFrom(previous);
            
            assertEquals(new BigDecimal("0.1500"), percentage);
        }

        @Test
        @DisplayName("Should calculate percentage decrease correctly")
        void shouldCalculatePercentageDecreaseCorrectly() {
            Money previous = Money.ofUSD(new BigDecimal("100000.00"));
            Money current = Money.ofUSD(new BigDecimal("90000.00"));
            
            BigDecimal percentage = current.percentageIncreaseFrom(previous);
            
            assertEquals(new BigDecimal("-0.1000"), percentage);
        }

        @Test
        @DisplayName("Should throw when calculating percentage from zero")
        void shouldThrowWhenCalculatingPercentageFromZero() {
            Money zero = Money.zeroUSD();
            Money current = Money.ofUSD(new BigDecimal("100000.00"));
            
            IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> current.percentageIncreaseFrom(zero)
            );
            
            assertTrue(exception.getMessage().contains("zero"));
        }
    }

    @Nested
    @DisplayName("Edge Cases")
    class EdgeCases {

        @Test
        @DisplayName("Should identify zero money")
        void shouldIdentifyZeroMoney() {
            Money zero = Money.zeroUSD();
            Money positive = Money.ofUSD(new BigDecimal("0.01"));
            
            assertTrue(zero.isZero());
            assertFalse(positive.isZero());
        }

        @Test
        @DisplayName("Should identify positive money")
        void shouldIdentifyPositiveMoney() {
            Money zero = Money.zeroUSD();
            Money positive = Money.ofUSD(new BigDecimal("100.00"));
            
            assertTrue(positive.isPositive());
            assertFalse(zero.isPositive());
        }

        @Test
        @DisplayName("Should handle large amounts correctly")
        void shouldHandleLargeAmountsCorrectly() {
            BigDecimal largeAmount = new BigDecimal("999999999999.99");
            
            Money money = Money.ofUSD(largeAmount);
            
            assertEquals(new BigDecimal("999999999999.99"), money.getAmount());
            assertTrue(money.isPositive());
        }

        @Test
        @DisplayName("Should handle precision correctly")
        void shouldHandlePrecisionCorrectly() {
            Money money = Money.ofUSD(new BigDecimal("100.12345"));
            
            assertEquals(2, money.getAmount().scale());
            assertEquals(new BigDecimal("100.12"), money.getAmount());
        }

        @Test
        @DisplayName("Should handle very small amounts correctly")
        void shouldHandleVerySmallAmountsCorrectly() {
            Money money = Money.ofUSD(new BigDecimal("0.01"));
            
            assertEquals(new BigDecimal("0.01"), money.getAmount());
            assertTrue(money.isPositive());
            assertFalse(money.isZero());
        }
    }

    @Nested
    @DisplayName("Money Equality")
    class MoneyEquality {

        @Test
        @DisplayName("Should be equal when amount and currency match")
        void shouldBeEqualWhenAmountAndCurrencyMatch() {
            Money money1 = Money.ofUSD(new BigDecimal("1000.00"));
            Money money2 = Money.ofUSD(new BigDecimal("1000.00"));
            
            assertEquals(money1, money2);
            assertTrue(money1.equals(money2));
        }

        @Test
        @DisplayName("Should have same hash code when equal")
        void shouldHaveSameHashCodeWhenEqual() {
            Money money1 = Money.ofUSD(new BigDecimal("1000.00"));
            Money money2 = Money.ofUSD(new BigDecimal("1000.00"));
            
            assertEquals(money1.hashCode(), money2.hashCode());
        }

        @Test
        @DisplayName("Should not be equal when amounts differ")
        void shouldNotBeEqualWhenAmountsDiffer() {
            Money money1 = Money.ofUSD(new BigDecimal("1000.00"));
            Money money2 = Money.ofUSD(new BigDecimal("2000.00"));
            
            assertNotEquals(money1, money2);
            assertNotEquals(money1.hashCode(), money2.hashCode());
        }

        @Test
        @DisplayName("Should not be equal when currencies differ")
        void shouldNotBeEqualWhenCurrenciesDiffer() {
            Money usd = Money.ofUSD(new BigDecimal("1000.00"));
            Money eur = Money.ofEUR(new BigDecimal("1000.00"));
            
            assertNotEquals(usd, eur);
        }

        @Test
        @DisplayName("Should be equal to itself")
        void shouldBeEqualToItself() {
            Money money = Money.ofUSD(new BigDecimal("1000.00"));
            
            assertEquals(money, money);
        }

        @Test
        @DisplayName("Should not be equal to null")
        void shouldNotBeEqualToNull() {
            Money money = Money.ofUSD(new BigDecimal("1000.00"));
            
            assertNotEquals(null, money);
        }

        @Test
        @DisplayName("Should not be equal to different type")
        void shouldNotBeEqualToDifferentType() {
            Money money = Money.ofUSD(new BigDecimal("1000.00"));
            
            assertNotEquals("1000.00", money);
            assertNotEquals(1000, money);
        }
    }

    @Nested
    @DisplayName("Money String Representation")
    class MoneyStringRepresentation {

        @Test
        @DisplayName("Should format toString correctly")
        void shouldFormatToStringCorrectly() {
            Money money = Money.ofUSD(new BigDecimal("1234.56"));
            
            String result = money.toString();
            
            assertEquals("USD 1234.56", result);
        }

        @Test
        @DisplayName("Should format zero toString correctly")
        void shouldFormatZeroToStringCorrectly() {
            Money zero = Money.zeroUSD();
            
            String result = zero.toString();
            
            assertEquals("USD 0.00", result);
        }
    }

    @Nested
    @DisplayName("Currency Operations")
    class CurrencyOperations {

        @Test
        @DisplayName("Should throw when adding different currencies")
        void shouldThrowWhenAddingDifferentCurrencies() {
            Money usd = Money.ofUSD(new BigDecimal("100.00"));
            Money eur = Money.ofEUR(new BigDecimal("100.00"));
            
            IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> usd.add(eur)
            );
            
            assertTrue(exception.getMessage().contains("different currencies"));
        }

        @Test
        @DisplayName("Should throw when subtracting different currencies")
        void shouldThrowWhenSubtractingDifferentCurrencies() {
            Money usd = Money.ofUSD(new BigDecimal("100.00"));
            Money eur = Money.ofEUR(new BigDecimal("50.00"));
            
            IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> usd.subtract(eur)
            );
            
            assertTrue(exception.getMessage().contains("different currencies"));
        }

        @Test
        @DisplayName("Should throw when calculating percentage with different currencies")
        void shouldThrowWhenCalculatingPercentageWithDifferentCurrencies() {
            Money usd = Money.ofUSD(new BigDecimal("100000.00"));
            Money eur = Money.ofEUR(new BigDecimal("90000.00"));
            
            IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> usd.percentageIncreaseFrom(eur)
            );
            
            assertTrue(exception.getMessage().contains("different currencies"));
        }
    }

    @Nested
    @DisplayName("Money with Currency Code")
    class MoneyWithCurrencyCode {

        @Test
        @DisplayName("Should create money with valid currency code string")
        void shouldCreateMoneyWithValidCurrencyCodeString() {
            Money money = Money.of(new BigDecimal("100.00"), "USD");
            
            assertEquals(new BigDecimal("100.00"), money.getAmount());
            assertEquals("USD", money.getCurrencyCode());
        }

        @Test
        @DisplayName("Should throw when currency code is null")
        void shouldThrowWhenCurrencyCodeIsNull() {
            NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> Money.of(BigDecimal.TEN, (String) null)
            );
            
            assertEquals("Currency code cannot be null", exception.getMessage());
        }
    }

    @Nested
    @DisplayName("Immutability")
    class Immutability {

        @Test
        @DisplayName("Should return new instance on add")
        void shouldReturnNewInstanceOnAdd() {
            Money original = Money.ofUSD(new BigDecimal("100.00"));
            Money other = Money.ofUSD(new BigDecimal("50.00"));
            
            Money result = original.add(other);
            
            assertNotSame(original, result);
            assertEquals(new BigDecimal("100.00"), original.getAmount());
        }

        @Test
        @DisplayName("Should return new instance on subtract")
        void shouldReturnNewInstanceOnSubtract() {
            Money original = Money.ofUSD(new BigDecimal("100.00"));
            Money other = Money.ofUSD(new BigDecimal("50.00"));
            
            Money result = original.subtract(other);
            
            assertNotSame(original, result);
            assertEquals(new BigDecimal("100.00"), original.getAmount());
        }

        @Test
        @DisplayName("Should return new instance on multiply")
        void shouldReturnNewInstanceOnMultiply() {
            Money original = Money.ofUSD(new BigDecimal("100.00"));
            
            Money result = original.multiply(new BigDecimal("2"));
            
            assertNotSame(original, result);
            assertEquals(new BigDecimal("100.00"), original.getAmount());
        }
    }
}
