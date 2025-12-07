package core;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.firefox.FirefoxDriver;
import utils.Helper;

import java.time.Duration;

public class DriverManager extends Helper {

    // Sử dụng ThreadLocal để đảm bảo an toàn khi chạy song song (Parallel Execution)
    private static final ThreadLocal<WebDriver> _webDriver = new ThreadLocal<>();

    /**
     * Constructor mặc định: Lấy loại browser từ cấu hình TestSettings
     */
    public DriverManager() {
        super();
        initializeDriver(TestSettings.BROWSER_TYPE);
    }

    /**
     * Constructor tùy chọn: Chỉ định loại browser cụ thể
     * @param browserType tên trình duyệt (chrome, firefox, edge)
     */
    public DriverManager(String browserType) {
        super();
        initializeDriver(browserType);
    }

    /**
     * Khởi tạo WebDriver dựa trên loại trình duyệt
     */
    public void initializeDriver(String browserType) {
        logger.info("Initializing browser: {}", browserType);
        WebDriver driver;

        try {
            switch (browserType.toLowerCase()) {
                case "chrome":
                    ChromeOptions chromeOptions = new ChromeOptions();
                    // Fix lỗi connection 403 trên Chrome mới
                    chromeOptions.addArguments("--remote-allow-origins=*");

                    // Cấu hình kích thước màn hình từ TestSettings
                    if (TestSettings.SCREEN_RESOLUTION != null && !TestSettings.SCREEN_RESOLUTION.isEmpty()) {
                        chromeOptions.addArguments(String.format("--window-size=%s", TestSettings.SCREEN_RESOLUTION));
                    } else {
                        chromeOptions.addArguments("--start-maximized");
                    }

                    // Cấu hình Headless (chạy ngầm)
                    if (TestSettings.HEADLESS) {
                        chromeOptions.addArguments("--headless=new");
                        logger.info("Running in Headless mode");
                    }

                    driver = new ChromeDriver(chromeOptions);
                    break;

                case "firefox":
                    driver = new FirefoxDriver();
                    break;

                case "edge":
                    driver = new EdgeDriver();
                    break;

                default:
                    logger.error("Unsupported browser type: {}", browserType);
                    throw new IllegalArgumentException("Unsupported browser type: " + browserType);
            }

            // --- Cấu hình Timeouts chung cho toàn bộ dự án ---
            driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(TestSettings.DEFAULT_TIMEOUT));
            driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(TestSettings.DEFAULT_TIMEOUT));

            // Lưu driver vào ThreadLocal
            _webDriver.set(driver);
            logger.info("{} driver initialized successfully", browserType);

        } catch (Exception e) {
            logger.error("Failed to initialize {} browser", browserType, e);
            throw e;
        }
    }

    /**
     * Lấy driver của luồng hiện tại
     */
    public static WebDriver getDriver() {
        WebDriver driver = _webDriver.get();
        if (driver == null) {
            throw new IllegalStateException("Driver has not been initialized. Call new DriverManager() first.");
        }
        return driver;
    }

    /**
     * Điều hướng đến URL
     */
    public void navigateTo(String url) {
        logger.info("Navigating to URL: {}", url);
        try {
            getDriver().get(url);
        } catch (Exception e) {
            logger.error("Failed to navigate to URL: {}", url, e);
            throw e;
        }
    }

    /**
     * Đóng trình duyệt và xóa driver khỏi ThreadLocal
     */
    public void quit() {
        WebDriver driver = _webDriver.get();
        if (driver != null) {
            logger.info("Quitting WebDriver");
            try {
                driver.quit();
            } catch (Exception e) {
                logger.error("Error while quitting driver", e);
            } finally {
                // Luôn luôn remove driver khỏi ThreadLocal để tránh leak memory
                _webDriver.remove();
                logger.debug("Driver removed from ThreadLocal");
            }
        } else {
            logger.warn("Attempted to quit a null driver");
        }
    }

    /**
     * Wrapper tìm element (có thể mở rộng thêm Wait tại đây nếu cần)
     */
    public WebElement findElement(By selector) {
        return getDriver().findElement(selector);
    }

    public String getTitle() {
        return getDriver().getTitle();
    }
}