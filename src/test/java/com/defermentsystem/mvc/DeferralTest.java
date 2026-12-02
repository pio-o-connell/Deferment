package com.defermentsystem.mvc;

import java.io.File;
import java.time.Duration;
import java.util.List;
import org.junit.*;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;

import com.github.springtestdbunit.DbUnitTestExecutionListener;
import com.github.springtestdbunit.annotation.DatabaseOperation;
import com.github.springtestdbunit.annotation.DatabaseSetup;
import com.defermentsystem.domain.Deferral;
import com.defermentsystem.repository.DeferralDAO;



// TODO: Auto-generated Javadoc

@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration({ "classpath:repository-context.xml" })
@TestExecutionListeners({ DependencyInjectionTestExecutionListener.class,
		DbUnitTestExecutionListener.class })
public class DeferralTest {
	
	/** The DeferralDAO. */
	@Autowired
	DeferralDAO deferralDAO;
	
	/** The driver. */
	private WebDriver driver;
	
	/** The base url. */
	private String baseUrl;
	
	/** The verification errors. */
	private StringBuffer verificationErrors = new StringBuffer();

	 
  	@Before
	  public void setUp() throws Exception {
	    driver = HeadlessChromeDriver.create();
	    baseUrl = System.getProperty("deferment.ui.baseUrl", "http://localhost:8080/SpringWebProject").replaceAll("/+$", "");
	    driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(3));
	  }
	
	 
  	@Test
	  @DatabaseSetup(value = "classpath:databaseEntries.xml", type = DatabaseOperation.CLEAN_INSERT)
	  public void testCreateDeferral() throws Exception {
		
	    UiLogin.loginAs(driver, baseUrl, "R0004444");
	    int rowsBefore = deferralDAO.countRows();
	    driver.get(baseUrl + "/admin/deferral/addModuleDeferralPage1");
	    assertEquals("R0004444", driver.findElement(By.id("studentId")).getAttribute("value"));
	    driver.findElement(By.cssSelector("input[type=\"submit\"]")).click();

	    WebElement elem = driver.findElement(By.cssSelector("input[type='file']"));
	    elem.sendKeys(new File("src/main/webapp/resources/form/Withdrawal_Form.pdf").getAbsolutePath());
	    
	    new Select(driver.findElement(By.id("moduleId"))).selectByVisibleText("Cloud Application Frameworks");
	    new Select(driver.findElement(By.id("programmeId"))).selectByVisibleText("24248");
	    
	    //getting Selenium to properly click on the "Save" button.Neither sendKeys() or type() was working
	    driver.findElement(By.xpath("//input[@value='Save']")).click(); 
	      
	    //instructing Selenium to wait for following page to load by searching for element on next page
	    WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(40));
	    WebElement element2 = wait.until(ExpectedConditions.elementToBeClickable(By.id("myTable")));
	   
	    int rowCount = deferralDAO.countRows();
		assertEquals(rowsBefore + 1, rowCount);

		// Confirm correct Module Codes;
		List<Deferral> studentDeferrals = deferralDAO.listDeferralsByStudent("R0004444");
		assertEquals("COMP8040", studentDeferrals.get(0).getModuleId());
		assertEquals("KCMSD_Y5",studentDeferrals.get(0).getProgrammeId());
	  }
	
	

  	@Test
	  @DatabaseSetup(value = "classpath:databaseEntries.xml", type = DatabaseOperation.CLEAN_INSERT)
	  public void testCreateDeferralProg() throws Exception {
	    UiLogin.loginAs(driver, baseUrl, "R0004444");
	    int rowsBefore = deferralDAO.countRows();
	    driver.get(baseUrl + "/admin/deferral/addProgrammeDeferralPage1");
	    assertEquals("R0004444", driver.findElement(By.id("studentId")).getAttribute("value"));
	    driver.findElement(By.cssSelector("input[type=\"submit\"]")).click();
	    
	    WebElement elem = driver.findElement(By.cssSelector("input[type='file']"));
	    elem.sendKeys(new File("src/main/webapp/resources/form/Withdrawal_Form.pdf").getAbsolutePath());
	    
	    new Select(driver.findElement(By.id("programmeId"))).selectByVisibleText("KCMSD_Y5");
	    
	    driver.findElement(By.xpath("//input[@value='Save']")).click();
	    
	    WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(40));
	    WebElement element2 = wait.until(ExpectedConditions.elementToBeClickable(By.id("myTable")));
	    
	    int rowCount = deferralDAO.countRows();
		assertEquals(rowsBefore + 1, rowCount);
	  }
	  
	
   	@After
	   public void tearDown() throws Exception {
	    if (driver != null) {
	      driver.quit();
	    }
	    String verificationErrorString = verificationErrors.toString();
	    if (!"".equals(verificationErrorString)) {
	      fail(verificationErrorString);
	    }
	    
	  }

	
}

