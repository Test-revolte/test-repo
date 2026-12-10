package com.goodthings;

import java.time.Duration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Browser acceptance tests for the demo storefront contract. Start the site on
 * localhost:4173 first, or override it with -Dsite.url=http://host:port/.
 */
class ShoppingSiteTest {
    private static final By MUG_CARD = By.cssSelector("[data-product-id='mug']");
    private static final By CART_COUNT = By.id("cart-count");
    private static final By CART_DIALOG = By.cssSelector("#cart-dialog[open]");
    private static final By MUG_CART_ROW = By.cssSelector("#cart-items [data-cart-item='mug']");
    private static final By CART_EMPTY = By.id("cart-empty");
    private static final By CART_SUMMARY = By.id("cart-summary");
    private static final By CART_SUBTOTAL = By.id("cart-subtotal");

    private WebDriver driver;
    private WebDriverWait wait;

    @BeforeEach
    void openStorefront() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new", "--no-sandbox", "--disable-dev-shm-usage", "--window-size=1440,1000");
        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(8));
        String siteUrl = System.getProperty("site.url", "http://localhost:4173/");
        driver.get(siteUrl);
    }

    @AfterEach
    void closeBrowser() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    @DisplayName("AC-1 TC-SHOP-001 shows the demo product catalog")
    void showsProductCatalog() {
        assertTrue(wait.until(ExpectedConditions.visibilityOfElementLocated(MUG_CARD)).isDisplayed());
        assertTrue(driver.findElement(MUG_CARD).getText().contains("The Everyday Mug"));
        assertTrue(driver.findElement(By.cssSelector("[data-product-id='throw']")).getText().contains("The Soft Throw"));
        assertTrue(driver.findElement(By.cssSelector("[data-product-id='lamp']")).getText().contains("The Sunday Lamp"));
        assertTrue(driver.findElement(MUG_CARD).getText().contains("$24.00"));
    }

    @Test
    @DisplayName("AC-2 TC-SHOP-002 adding a product updates the bag")
    void addingProductUpdatesBag() {
        addMugToBag();
        wait.until(ExpectedConditions.textToBe(CART_COUNT, "1"));
        assertEquals("1", driver.findElement(CART_COUNT).getText());
        assertTrue(driver.findElement(By.id("open-cart")).getAttribute("aria-label").contains("1 item"));

        openBag();
        assertTrue(wait.until(ExpectedConditions.visibilityOfElementLocated(MUG_CART_ROW)).getText().contains("The Everyday Mug"));
        assertEquals("$24.00", driver.findElement(CART_SUBTOTAL).getText());
    }

    @Test
    @DisplayName("AC-3 TC-SHOP-003 quantity changes recalculate subtotal and removal empties the bag")
    void quantitySubtotalAndRemovalStayInSync() {
        addMugToBag();
        addMugToBag();
        openBag();

        assertEquals("2", driver.findElement(By.cssSelector("[data-cart-item='mug'] .quantity-value")).getText());
        assertEquals("$48.00", driver.findElement(CART_SUBTOTAL).getText());

        driver.findElement(By.cssSelector("[data-cart-item='mug'] [aria-label='Increase quantity for The Everyday Mug']")).click();
        wait.until(ExpectedConditions.textToBe(By.cssSelector("[data-cart-item='mug'] .quantity-value"), "3"));
        assertEquals("$72.00", driver.findElement(CART_SUBTOTAL).getText());

        driver.findElement(By.cssSelector("[data-cart-item='mug'] [aria-label='Decrease quantity for The Everyday Mug']")).click();
        wait.until(ExpectedConditions.textToBe(By.cssSelector("[data-cart-item='mug'] .quantity-value"), "2"));
        assertEquals("$48.00", driver.findElement(CART_SUBTOTAL).getText());

        driver.findElement(By.cssSelector("[data-cart-item='mug'] [aria-label='Remove The Everyday Mug']")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(CART_EMPTY));
        assertFalse(driver.findElement(CART_SUMMARY).isDisplayed());
        assertEquals("0", driver.findElement(CART_COUNT).getText());
    }

    @Test
    @DisplayName("AC-3 TC-SHOP-004 decrementing the minimum quantity removes the item")
    void decrementAtMinimumQuantityRemovesItem() {
        addMugToBag();
        openBag();
        assertEquals("1", driver.findElement(By.cssSelector("[data-cart-item='mug'] .quantity-value")).getText());

        driver.findElement(By.cssSelector("[data-cart-item='mug'] [aria-label='Decrease quantity for The Everyday Mug']")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(CART_EMPTY));
        assertTrue(driver.findElements(MUG_CART_ROW).isEmpty());
        assertEquals("0", driver.findElement(CART_COUNT).getText());
    }

    @Test
    @DisplayName("AC-4 TC-SHOP-005 an empty bag cannot place an order")
    void emptyBagCannotCheckout() {
        openBag();
        assertTrue(driver.findElement(CART_EMPTY).isDisplayed());
        assertFalse(driver.findElement(By.id("checkout-button")).isEnabled());
    }

    @Test
    @DisplayName("AC-4 TC-SHOP-006 demo checkout confirms and clears the bag without payment")
    void demoCheckoutConfirmsAndClearsBag() {
        addMugToBag();
        openBag();
        driver.findElement(By.id("checkout-button")).click();

        By confirmation = By.id("checkout-message");
        assertTrue(wait.until(ExpectedConditions.visibilityOfElementLocated(confirmation)).getText().contains("Your order is in"));
        wait.until(ExpectedConditions.textToBe(CART_COUNT, "0"));
        assertTrue(driver.findElement(confirmation).getText().contains("no payment"));

        if (!driver.findElement(CART_EMPTY).isDisplayed()) {
            openBag();
        }
        assertTrue(driver.findElement(CART_EMPTY).isDisplayed());
        assertTrue(driver.findElements(MUG_CART_ROW).isEmpty());
    }

    private void addMugToBag() {
        wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("[data-product-id='mug'] [aria-label='Add The Everyday Mug to bag']"))).click();
    }

    private void openBag() {
        driver.findElement(By.id("open-cart")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(CART_DIALOG));
    }
}
