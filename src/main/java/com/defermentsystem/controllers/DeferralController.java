package com.defermentsystem.controllers;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.Principal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.mail.MailException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.defermentsystem.domain.Deferral;
import com.defermentsystem.domain.LecturerNotification;
import com.defermentsystem.domain.Mail;
import com.defermentsystem.domain.Module;
import com.defermentsystem.domain.Programme;
import com.defermentsystem.domain.Student;
import com.defermentsystem.service.DeferralService;
import com.defermentsystem.service.GoogleDriveDocumentStorage;
import com.defermentsystem.service.LecturerService;
import com.defermentsystem.service.ModuleService;
import com.defermentsystem.service.ProgrammeService;
import com.defermentsystem.service.StudentService;
import com.defermentsystem.exceptions.AssignmentMissingException;
import com.defermentsystem.exceptions.FormUploadException;
import com.defermentsystem.exceptions.InvalidDeferralStateException;


@Controller
@RequestMapping("/admin/deferral")
public class DeferralController {

	private static final Logger logger = LoggerFactory.getLogger(DeferralController.class);
	private static final long MAX_DOCUMENT_SIZE = 5L * 1024L * 1024L;

	@Autowired
	DeferralService deferralService;
	@Autowired
	ModuleService moduleService;
	@Autowired
	ProgrammeService programmeService;
	@Autowired
	StudentService studentService;
	@Autowired
	LecturerService lecturerService;
	@Autowired
	private ServletContext servletContext;
	@Autowired
	private Mail mail;
	@Autowired
	private GoogleDriveDocumentStorage driveStorage;

	/*
	 * Only these fields may be bound from a submitted form. Identity, lecturer assignment, decision and
	 * routing fields are always derived on the server and can never be set by a request parameter.
	 */
	@InitBinder("deferral")
	public void restrictBoundFields(WebDataBinder binder) {
		binder.setAllowedFields("studentId", "moduleId", "programmeId", "crn", "reason", "file");
	}

	@RequestMapping(value = "/listall", method = RequestMethod.GET)
	public String listAll(@RequestParam(value = "archived", required = false, defaultValue = "false") boolean archived,
			ModelMap model) {
		Date date = new java.util.Date();
		List<Deferral> listDefferals = deferralService.listDeferralDetails(archived);
		model.addAttribute("deferrals", listDefferals);
		model.addAttribute("students", studentService.listStudents());
		model.addAttribute("lecturers", lecturerService.listLecturers());
		model.addAttribute("registrations", deferralService.listRegistrationChoices());
		model.addAttribute("showArchived", archived);
		if (!model.containsAttribute("message")) {
			model.addAttribute("message", "List of deferrals");
		}
		model.addAttribute("now", date);
		return "displayDeferrals";
	}
	
	
	@RequestMapping(value = "/list/id/{programmeId}", method = RequestMethod.GET)
	public String listDeferralsByProgrammeId(@PathVariable String programmeId, ModelMap model) {
		List<Deferral> listDeferrals = deferralService.listDeferralsByProgramme(programmeId);
		model.addAttribute("deferrals", listDeferrals);
		return "displayDeferrals";
	}
	
	
	@RequestMapping(value = "/list/moduleId/{moduleId}", method = RequestMethod.GET)
	public String listDeferralsByModuleId(@PathVariable String moduleId, ModelMap model) {
		List<Deferral> listDeferrals = deferralService.listDeferralsByModule(moduleId);
		model.addAttribute("deferrals", listDeferrals);
		return "displayDeferrals";
	}
	
	
	@RequestMapping(value = "/list/coordinatorId/{coordinatorId}", method = RequestMethod.GET)
	public String listDeferralsByCoordinatorId(@PathVariable String coordinatorId, ModelMap model){
		List<Deferral> listDeferrals = deferralService.listDeferralsByCoordinatorId(coordinatorId);
		model.addAttribute("deferrals", listDeferrals);
		model.addAttribute("message", "All deferrals for "+ coordinatorId);
		return "displayDeferrals";
	}
	
	
	 
	@RequestMapping(value = "/list/unapproved/coordinatorId/{coordinatorId}", method = RequestMethod.GET)
	public String listUnapprovedDeferralsByCoordinatorId(@PathVariable String coordinatorId, ModelMap model){
		List<Deferral> listDeferrals = deferralService.listUnapprovedDeferralsByCoordinatorId(coordinatorId);
		model.addAttribute("deferrals", listDeferrals);
		model.addAttribute("message", "All unapproved deferrals for "+ coordinatorId);
		return "displayDeferrals";
	}
	
	

	 
	@RequestMapping(value = "/advancedlist", method = RequestMethod.GET)
	public String advancedSearch() {
		return "displayDeferralsByStudent";
	}
	
	
	@RequestMapping(value = "/advancedlist/studentId/{studentId}", method = RequestMethod.GET)
	public String listDeferralsByStudent(@PathVariable String studentId,
			ModelMap model) {
		Date date = new java.util.Date();
		List<Deferral> listDefferals = deferralService.listDeferralsByStudent(studentId);
		model.addAttribute("deferrals", listDefferals);
		model.addAttribute("now", date);
		return "displayDeferrals";

	}
	
	
	
	
	
	/*This method will display a View for the user to enter his/her student Id*/
	
	@RequestMapping(value = "/addModuleDeferralPage1", method = RequestMethod.GET)
	public String addModuleDeferralPage1(Principal principal, ModelMap model) {
		requireStudent(principal, null);
		populateModuleForm(principal.getName(), model);
		Deferral deferral = new Deferral();
		deferral.setStudentId(principal.getName());
		model.addAttribute("deferral", deferral);
		return "newModuleDeferralPage2";
	}

	private void populateModuleForm(String studentId, ModelMap model) {
		Student student = studentService.getStudent(studentId);
		model.addAttribute("studentFirstName", student.getFirstName());
		model.addAttribute("studentLastName", student.getLastName());
		model.addAttribute("studentId", studentId);
		model.addAttribute("moduleList", moduleService.listStudentModules(studentId));
	}

	private void populateProgrammeForm(String studentId, ModelMap model) {
		Student student = studentService.getStudent(studentId);
		model.addAttribute("studentFirstName", student.getFirstName());
		model.addAttribute("studentLastName", student.getLastName());
		model.addAttribute("studentId", studentId);
		String programmeId = programmeService.getStudentProgrammeId(studentId);
		model.addAttribute("studentProgramme", programmeId);
		model.addAttribute("moduleList", moduleService.listStudentModules(studentId));
	}

	private String submissionMessage(RuntimeException e) {
		if (e instanceof AssignmentMissingException) {
			return e.getMessage();
		}
		if (e instanceof NumberFormatException || e instanceof org.springframework.dao.DataAccessException) {
			return "Creation of deferral failed. Check the selected module and PDF.";
		}
		return "Creation of deferral failed. " + e.getMessage();
	}
	
	/* Once the user enters their student Id, this method will display 
	 * the student's details and their corresponding modules.
	*/	
	
	@RequestMapping(value = "/addModuleDeferralPage1", method = RequestMethod.POST)
	public String displayModuleDeferralPage1(
			@ModelAttribute("deferral") @Valid Deferral deferral, BindingResult result,
			Principal principal, ModelMap model) {
		requireStudent(principal, deferral.getStudentId());

		if (result.hasErrors()) {
			return "newModuleDeferralPage1";
		}
		
		//Get the student's FirstName,LastName and Registered Modules
		try{
		String studentId=principal.getName();
		List<Module> listStudentModules = moduleService.listStudentModules(studentId);
		Student student=studentService.getStudent(studentId);
		model.addAttribute("studentFirstName",student.getFirstName());
		model.addAttribute("studentLastName",student.getLastName());
		model.addAttribute("studentId",studentId);
		model.addAttribute("moduleList",listStudentModules );
		model.addAttribute("deferral", deferral);
		return "newModuleDeferralPage2";
		}
		catch(Exception e)
		{
			model.addAttribute("message", "Student ID could not be found, please try again");
			return "newModuleDeferralPage1";
		}

	}
	
	/* This method will create the deferral entry for the specfic module.
	*/	
	@RequestMapping(value = "/addModuleDeferralPage2", method = RequestMethod.POST)
	public String displayModuleDeferralPage2(
			@ModelAttribute("deferral") Deferral deferral,@RequestParam("file") MultipartFile file,
			BindingResult result, Principal principal, ModelMap model, RedirectAttributes redirectAttributes) {
		requireStudent(principal, deferral.getStudentId());
		if (result.hasErrors()) {
			model.addAttribute("message", "Creation of deferral failed. Check the submitted information.");
			return "displayError";
		}

		Module module;
		Student student;
		int crnNumber;
		int deferralId;
		try {
			byte[] document = validateImage(file);
			crnNumber = deferral.getCrn() > 0 ? deferral.getCrn() : Integer.parseInt(deferral.getProgrammeId());
			module = moduleService.getModuleByCrn(crnNumber);
			student = studentService.getStudent(deferral.getStudentId());
			deferralId = deferralService.submitModuleDeferral(deferral.getStudentId(), module.getModuleId(),
					crnNumber, deferral.getReason(), document, uploadDirectory());
		} catch (FormUploadException | IllegalArgumentException | AssignmentMissingException
				| org.springframework.dao.EmptyResultDataAccessException e) {
			logger.warn("Module deferral validation failed", e);
			model.addAttribute("message", e instanceof FormUploadException
					? "Creation of deferral failed. Check the selected module and PDF."
					: submissionMessage((RuntimeException) e));
			populateModuleForm(deferral.getStudentId(), model);
			return "newModuleDeferralPage2";
		} catch (IOException | DataAccessException e) {
			model.addAttribute("message", "Creation of deferral failed. Please try again.");
			logger.error("Module deferral submission failed", e);
			return "displayError";
		}

		String notice = "Your module deferral application has been submitted and assigned to the module lecturer.";
		try {
			mail.sendModuleDeferralMail(student.getFirstName() + " " + student.getLastName(),
					student.getStudentId(), module.getModuleId(), crnNumber);
		} catch (MailException e) {
			logger.error("Module deferral committed, but the admissions email failed", e);
			notice = "Deferral saved, but the admissions notification could not be sent.";
		}
		if (!notifyLecturers(Collections.singletonList(deferralId))) {
			notice += " The lecturer notification could not be sent.";
		}
		redirectAttributes.addFlashAttribute("message", notice);
		return "redirect:/student/applications";
	}

	/** Emails the lecturers of the submitted modules. Failures are logged; the submission is already saved. */
	private boolean notifyLecturers(Collection<Integer> deferralIds) {
		try {
			boolean allSent = true;
			for (LecturerNotification notification : deferralService.listLecturerNotifications(deferralIds)) {
				try {
					mail.sendLecturerNotificationMail(notification);
				} catch (MailException e) {
					logger.error("Could not notify lecturer " + notification.getLecturer().getLectId(), e);
					allSent = false;
				}
			}
			return allSent;
		} catch (RuntimeException e) {
			logger.error("Could not work out which lecturers to notify", e);
			return false;
		}
	}

	private byte[] validateImage(MultipartFile image) throws IOException {
		if (image == null || image.isEmpty() || image.getSize() > MAX_DOCUMENT_SIZE) {
			throw new FormUploadException("A PDF document up to 5 MB is required.");
		}
		byte[] document = image.getBytes();
		if (document.length < 10 || document[0] != '%' || document[1] != 'P'
				|| document[2] != 'D' || document[3] != 'F' || document[4] != '-') {
			throw new FormUploadException("The uploaded content is not a PDF document.");
		}
		int eofStart = Math.max(0, document.length - 1024);
		boolean hasEndMarker = false;
		for (int i = eofStart; i <= document.length - 5; i++) {
			if (document[i] == '%' && document[i + 1] == '%' && document[i + 2] == 'E'
					&& document[i + 3] == 'O' && document[i + 4] == 'F') {
				hasEndMarker = true;
				break;
			}
		}
		if (!hasEndMarker) {
			throw new FormUploadException("The uploaded PDF is incomplete.");
		}
		return document;
	}

	private Path uploadDirectory() throws IOException {
		if (driveStorage != null && driveStorage.isEnabled()) {
			return null;
		}
		String root = servletContext.getRealPath("/");
		if (root == null) {
			throw new IOException("The deployed application has no filesystem path for uploaded forms.");
		}
		return Paths.get(root, "WEB-INF", "uploadedForms");
	}
	

	
	/*This method will display a View for the user to enter his/her student Id*/
	
	@RequestMapping(value = "/addProgrammeDeferralPage1", method = RequestMethod.GET)
	public String addProgrammeDeferralPage1(Principal principal, ModelMap model) {
		requireStudent(principal, null);
		Deferral deferral = new Deferral();
		deferral.setStudentId(principal.getName());
		try {
			populateProgrammeForm(principal.getName(), model);
			deferral.setProgrammeId((String) model.get("studentProgramme"));
		} catch (org.springframework.dao.DataAccessException e) {
			model.addAttribute("message", "No programme registration was found for your account.");
		}
		model.addAttribute("deferral", deferral);
		return "newProgrammeDeferralPage2";
	}
	
	/* Once the user enters their student Id, this method will display 
	 * the student's details and their corresponding Programme.
	*/	
	
	@RequestMapping(value = "/addProgrammeDeferralPage1", method = RequestMethod.POST)
	public String displayProgrammeDeferralPage1(
			@ModelAttribute("deferral") @Valid Deferral deferral, BindingResult result,
			Principal principal, ModelMap model) {
		requireStudent(principal, deferral.getStudentId());

		if (result.hasErrors()) {
			return "newProgrammeDeferralPage1";
		}
		
		//Get the student's FirstName,LastName and Registered Programme
		try{
		String studentId=principal.getName();
		Student student=studentService.getStudent(studentId);
		model.addAttribute("studentFirstName",student.getFirstName());
		model.addAttribute("studentLastName",student.getLastName());
		model.addAttribute("studentId",studentId);
		model.addAttribute("studentProgramme",programmeService.getStudentProgrammeId(studentId) );
		model.addAttribute("deferral", deferral);
		return "newProgrammeDeferralPage2";
		}
		catch(Exception e)
		{
			model.addAttribute("message", "Student ID could not be found, please try again");
			return "newModuleDeferralPage1";
		}
		

	}
	
	/* This method will create the deferral entry for the specfic programme and 
	 * all the corresponding modules.
	*/
	@RequestMapping(value = "/addProgrammeDeferralPage2", method = RequestMethod.POST)
	public String displayProgrammeDeferralPage2(
			@ModelAttribute("deferral") Deferral deferral,@RequestParam("file") MultipartFile file,
			BindingResult result, Principal principal, ModelMap model, RedirectAttributes redirectAttributes) {
		requireStudent(principal, deferral.getStudentId());

		if (result.hasErrors()) {
			model.addAttribute("message", "Creation of deferral failed. Check the submitted information.");
			return "displayError";
		}
		Student student;
		String programmeId;
		ArrayList<Integer> deferralIds;
		try {
			byte[] document = validateImage(file);
			programmeId = programmeService.getStudentProgrammeId(deferral.getStudentId());
			student = studentService.getStudent(deferral.getStudentId());
			deferralIds = deferralService.submitProgrammeDeferral(deferral.getStudentId(), programmeId,
					deferral.getReason(), document, uploadDirectory());
		} catch (FormUploadException | IllegalArgumentException | AssignmentMissingException e) {
			logger.warn("Programme deferral validation failed", e);
			model.addAttribute("message", e instanceof FormUploadException
					? "Creation of deferral failed. Check the selected programme and PDF."
					: submissionMessage((RuntimeException) e));
			try {
				populateProgrammeForm(deferral.getStudentId(), model);
			} catch (DataAccessException lookupFailure) {
				logger.warn("Could not repopulate the programme deferral form", lookupFailure);
			}
			return "newProgrammeDeferralPage2";
		} catch (IOException | DataAccessException e) {
			model.addAttribute("message", "Creation of deferral failed. Please try again.");
			logger.error("Programme deferral submission failed", e);
			return "displayError";
		}
		String notice = "Your programme deferral application has been submitted. "
				+ "Each module has been assigned to its module lecturer.";
		try {
			mail.sendProgrammeDeferralMail(student.getFirstName() + " " + student.getLastName(),
					student.getStudentId(), programmeId);
		} catch (MailException e) {
			logger.error("Programme deferral committed, but the admissions email failed", e);
			notice = "Deferral saved, but the admissions notification could not be sent.";
		}
		if (!notifyLecturers(deferralIds)) {
			notice += " The lecturer notification could not be sent.";
		}
		redirectAttributes.addFlashAttribute("message", notice);
		return "redirect:/student/applications";
	}
	

	/* Controlled deletion: the record is archived (hidden, history preserved) rather than physically deleted. */
	@RequestMapping(value= "/delete/id/{id}", method = RequestMethod.POST)
	public String deleteDeferral(@PathVariable int id,
			@RequestParam(value = "reason", required = false) String reason,
			RedirectAttributes redirectAttributes){
		try {
			deferralService.archiveDeferral(id, reason);
			redirectAttributes.addFlashAttribute("message",
					"Deferral " + id + " has been archived. Its decision history has been preserved.");
		} catch (InvalidDeferralStateException e) {
			redirectAttributes.addFlashAttribute("message", e.getMessage());
		}
		return "redirect:/admin/deferral/listall";
	}
	

	@RequestMapping(value = "/modify/id/{id}", method = RequestMethod.GET) 
	public String modifyDeferral(@PathVariable int id, Principal principal, ModelMap model) {
		Deferral deferralModify=deferralService.getDeferralForViewer(id);
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		boolean administrator = hasAuthority(authentication, "ROLE_ADMIN");
		boolean assignedLecturer = hasAuthority(authentication, "ROLE_LECTURER")
				&& principal.getName().equals(deferralModify.getLectId());
		model.addAttribute("canDecide", deferralModify.isPending() && (administrator || assignedLecturer));
		model.addAttribute("history", deferralService.listHistory(id));
		model.addAttribute("deferral", deferralModify);
		return "modifyDefForm";	} 
	
	@RequestMapping(value="/modify/id/{id}/decision", method = RequestMethod.POST)
	public String decideDeferral(@PathVariable int id, @RequestParam("approval") String approval,
			@RequestParam(value="rejectionReason", required=false) String rejectionReason,
			Principal principal, ModelMap model, RedirectAttributes redirectAttributes) {
		if (principal == null) {
			throw new AccessDeniedException("An authenticated lecturer or administrator is required.");
		}
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		String destination = hasAuthority(authentication, "ROLE_ADMIN") ? "redirect:/admin/deferral/listall"
				: "redirect:/lecturer/pending";
		if ("Rejected".equalsIgnoreCase(approval) && (rejectionReason == null || rejectionReason.trim().isEmpty())) {
			redirectAttributes.addFlashAttribute("message",
					"Deferral decision failed: a reason is required when rejecting an application.");
			return "redirect:/admin/deferral/modify/id/" + id;
		}
		try {
			deferralService.decideDeferral(id, principal.getName(), approval, rejectionReason);
		} catch (InvalidDeferralStateException e) {
			redirectAttributes.addFlashAttribute("message", "Deferral decision failed: " + e.getMessage());
			return destination;
		} catch (DataAccessException e) {
			logger.error("Deferral decision failed", e);
			redirectAttributes.addFlashAttribute("message", "Deferral decision failed. Please try again.");
			return destination;
		}
		redirectAttributes.addFlashAttribute("message", "The decision on application " + id + " has been recorded.");
		return destination;
	}
	
	
	
	@RequestMapping(value = "/downloadForm/id/{id}", method = RequestMethod.GET) 
	public @ResponseBody void downloadWithdrawalForm(@PathVariable int id, HttpServletRequest request, HttpServletResponse response) {   
		try {
			Principal principal = request.getUserPrincipal();
			Deferral deferral = deferralService.getDeferral(id);
			assertCanAccessDeferral(principal, deferral);
			if (driveStorage != null && driveStorage.isEnabled()) {
				try (InputStream input = driveStorage.open(deferralService.getDriveFileId(id));
						OutputStream output = response.getOutputStream()) {
					response.setContentType("application/pdf");
					response.setHeader("Content-Disposition",
							String.format("attachment; filename=\"%s.pdf\"", id));
					response.setHeader("X-Content-Type-Options", "nosniff");
					response.setHeader("Cache-Control", "private, no-store");
					input.transferTo(output);
					output.flush();
				}
				return;
			}
			String applicationRoot = servletContext.getRealPath("/");
			if (applicationRoot == null) {
			response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			return;
			}
			File uploadDirectory = new File(applicationRoot, "WEB-INF/uploadedForms").getCanonicalFile();
			File downloadFile = new File(uploadDirectory, id + ".pdf").getCanonicalFile();
			if (!downloadFile.toPath().startsWith(uploadDirectory.toPath()) || !downloadFile.isFile()) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
			}
			response.setContentType("application/pdf");
			response.setContentLength((int) downloadFile.length());
			response.setHeader("Content-Disposition",
				String.format("attachment; filename=\"%s\"", downloadFile.getName()));
			response.setHeader("X-Content-Type-Options", "nosniff");
			response.setHeader("Cache-Control", "private, no-store");
			try (FileInputStream inputStream = new FileInputStream(downloadFile);
				OutputStream outStream = response.getOutputStream()) {
			byte[] buffer = new byte[8192];
			int bytesRead;
			while ((bytesRead = inputStream.read(buffer)) != -1) {
				outStream.write(buffer, 0, bytesRead);
			}
			outStream.flush();
			}
		} catch (FileNotFoundException e) {
			try {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			} catch (IOException responseError) {
			logger.error("Could not report a missing supporting document", responseError);
			}
		} catch (IOException e) {
			logger.error("Could not read the requested supporting document", e);
			if (!response.isCommitted()) {
			try {
				response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			} catch (IOException responseError) {
				logger.error("Could not report a supporting-document download failure", responseError);
			}
			}
		}
	} 

	private void requireStudent(Principal principal, String submittedStudentId) {
		if (principal == null || principal.getName() == null
				|| (submittedStudentId != null && !principal.getName().equals(submittedStudentId))) {
			throw new AccessDeniedException("Students may submit or view only their own deferrals.");
		}
	}

	private void assertCanAccessDeferral(Principal principal, Deferral deferral) {
		if (principal == null || deferral == null) {
			throw new AccessDeniedException("An authenticated user with permission is required.");
		}
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (hasAuthority(authentication, "ROLE_ADMIN")) {
			return;
		}
		if (hasAuthority(authentication, "ROLE_LECTURER")
				&& (principal.getName().equals(deferral.getLectId())
						|| principal.getName().equals(deferral.getDecisionLecturerId()))) {
			return;
		}
		if (hasAuthority(authentication, "ROLE_LECTURER") && deferral.getGroupId() != null) {
			com.defermentsystem.domain.ProgrammeApplication application =
					deferralService.getProgrammeApplication(deferral.getGroupId());
			if (application != null && principal.getName().equals(application.getCoordinatorId())) {
				return;
			}
		}
		if (hasAuthority(authentication, "ROLE_USER")
				&& principal.getName().equals(deferral.getStudentId())) {
			return;
		}
		throw new AccessDeniedException("You are not authorised to access this deferral.");
	}

	private boolean hasAuthority(Authentication authentication, String authority) {
		if (authentication == null || authentication.getAuthorities() == null) {
			return false;
		}
		for (org.springframework.security.core.GrantedAuthority granted : authentication.getAuthorities()) {
			if (authority.equals(granted.getAuthority())) {
				return true;
			}
		}
		return false;
	}
	
	
}
