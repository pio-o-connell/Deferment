package com.defermentsystem.controllers;

import java.util.ArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.defermentsystem.domain.Deferral;
import com.defermentsystem.domain.ProgrammeApplication;
import com.defermentsystem.exceptions.AssignmentMissingException;
import com.defermentsystem.exceptions.InvalidDeferralStateException;
import com.defermentsystem.service.DeferralService;
import com.defermentsystem.service.LecturerService;
import com.defermentsystem.service.ProgrammeService;

/**
 * Administrator management of deferral records: administrative creation, corrections, reassignment and
 * controlled deletion (archival). Every operation is also authorised in the service layer.
 */
@Controller
@RequestMapping("/admin/deferral")
public class DeferralAdminController {

	private static final Logger logger = LoggerFactory.getLogger(DeferralAdminController.class);
	private static final String LIST = "redirect:/admin/deferral/listall";

	@Autowired
	DeferralService deferralService;
	@Autowired
	ProgrammeService programmeService;
	@Autowired
	LecturerService lecturerService;

	/** Read-only detail (with history) rendered into the View popup. */
	@RequestMapping(value = "/detail/id/{id}", method = RequestMethod.GET)
	public String detail(@PathVariable int id, ModelMap model) {
		Deferral deferral = deferralService.getDeferralForViewer(id);
		model.addAttribute("deferral", deferral);
		model.addAttribute("history", deferralService.listHistory(id));
		return "deferralDetailFragment";
	}

	@RequestMapping(value = "/group/{groupId}", method = RequestMethod.GET)
	public String group(@PathVariable int groupId, ModelMap model) {
		ProgrammeApplication application = deferralService.getProgrammeApplicationForViewer(groupId);
		model.addAttribute("application", application);
		model.addAttribute("lecturers", lecturerService.listLecturers());
		return "programmeApplicationDetail";
	}

	@RequestMapping(value = "/group/{groupId}/coordinator", method = RequestMethod.POST)
	public String reassignCoordinator(@PathVariable int groupId, @RequestParam("lecturerId") String lecturerId,
			@RequestParam("reason") String reason, RedirectAttributes redirectAttributes) {
		try {
			deferralService.reassignProgrammeCoordinator(groupId, lecturerId, reason);
			redirectAttributes.addFlashAttribute("message",
					"Oversight of the programme application has been reassigned and recorded in its history.");
		} catch (IllegalArgumentException | InvalidDeferralStateException e) {
			redirectAttributes.addFlashAttribute("message", "The coordinator could not be reassigned: " + e.getMessage());
		}
		return "redirect:/admin/deferral/group/" + groupId;
	}

	@RequestMapping(value = "/create", method = RequestMethod.POST)
	public String create(@RequestParam("type") String type,
			@RequestParam(value = "registration", required = false) String registration,
			@RequestParam(value = "studentId", required = false) String studentId,
			@RequestParam("reason") String reason, RedirectAttributes redirectAttributes) {
		try {
			ArrayList<Integer> ids;
			if ("programme".equals(type)) {
				String programmeId = programmeService.getStudentProgrammeId(studentId);
				ids = deferralService.createAdministrativeDeferral(studentId, null, 0, true, programmeId, reason);
			} else {
				String[] parts = registration == null ? new String[0] : registration.split(":", 2);
				if (parts.length != 2) {
					throw new IllegalArgumentException("Select the student and module.");
				}
				int crn = Integer.parseInt(parts[1]);
				ids = deferralService.createAdministrativeDeferral(parts[0], null, crn, false, null, reason);
			}
			redirectAttributes.addFlashAttribute("message",
					ids.size() + " deferral record(s) created and routed to the assigned lecturer(s).");
		} catch (NumberFormatException e) {
			redirectAttributes.addFlashAttribute("message", "Select the student and module.");
		} catch (IllegalArgumentException | AssignmentMissingException | InvalidDeferralStateException e) {
			redirectAttributes.addFlashAttribute("message", "The deferral could not be created: " + e.getMessage());
		} catch (DataAccessException e) {
			logger.error("Administrative deferral creation failed", e);
			redirectAttributes.addFlashAttribute("message",
					"The deferral could not be created. Check that the student is registered for the module.");
		}
		return LIST;
	}

	@RequestMapping(value = "/correct/id/{id}", method = RequestMethod.POST)
	public String correct(@PathVariable int id, @RequestParam(value = "reason", required = false) String reason,
			@RequestParam(value = "approval", required = false) String approval,
			@RequestParam(value = "rejectionReason", required = false) String rejectionReason,
			@RequestParam(value = "correctionReason", required = false) String correctionReason,
			RedirectAttributes redirectAttributes) {
		try {
			deferralService.correctDeferral(id, reason, approval, rejectionReason, correctionReason);
			redirectAttributes.addFlashAttribute("message",
					"Deferral " + id + " updated. Any change has been recorded in its history.");
		} catch (IllegalArgumentException | InvalidDeferralStateException e) {
			redirectAttributes.addFlashAttribute("message", "The deferral could not be updated: " + e.getMessage());
		}
		return LIST;
	}

	@RequestMapping(value = "/reassign/id/{id}", method = RequestMethod.POST)
	public String reassign(@PathVariable int id, @RequestParam("lecturerId") String lecturerId,
			@RequestParam("reason") String reason, RedirectAttributes redirectAttributes) {
		try {
			deferralService.reassignDeferral(id, lecturerId, reason);
			redirectAttributes.addFlashAttribute("message",
					"Deferral " + id + " reassigned. The previous lecturer and reason are in its history.");
		} catch (IllegalArgumentException | InvalidDeferralStateException e) {
			redirectAttributes.addFlashAttribute("message", "The deferral could not be reassigned: " + e.getMessage());
		}
		return LIST;
	}

	@RequestMapping(value = "/restore/id/{id}", method = RequestMethod.POST)
	public String restore(@PathVariable int id, RedirectAttributes redirectAttributes) {
		try {
			deferralService.restoreDeferral(id);
			redirectAttributes.addFlashAttribute("message", "Deferral " + id + " restored.");
		} catch (InvalidDeferralStateException e) {
			redirectAttributes.addFlashAttribute("message", e.getMessage());
		}
		return "redirect:/admin/deferral/listall?archived=true";
	}
}
