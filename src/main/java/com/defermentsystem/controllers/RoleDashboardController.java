package com.defermentsystem.controllers;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import com.defermentsystem.domain.Lecturer;
import com.defermentsystem.domain.Programme;
import com.defermentsystem.service.DeferralService;
import com.defermentsystem.service.LecturerService;
import com.defermentsystem.service.ModuleService;
import com.defermentsystem.service.ProgrammeService;

@Controller
public class RoleDashboardController {

	@Autowired
	private DeferralService deferralService;
	@Autowired
	private LecturerService lecturerService;
	@Autowired
	private ModuleService moduleService;
	@Autowired
	private ProgrammeService programmeService;

	@RequestMapping(value = "/student/dashboard", method = RequestMethod.GET)
	public String studentDashboard() {
		return "studentDashboard";
	}

	@RequestMapping(value = "/lecturer/dashboard", method = RequestMethod.GET)
	public String lecturerDashboard() {
		return "lecturerDashboard";
	}

	@RequestMapping(value = "/lecturer/pending", method = RequestMethod.GET)
	public String pendingDeferrals(Principal principal, ModelMap model) {
		requirePrincipal(principal);
		model.addAttribute("deferrals", deferralService.listPendingDeferralDetailsByLecturer(principal.getName()));
		model.addAttribute("processedView", Boolean.FALSE);
		model.addAttribute("oversightApplications",
				deferralService.listProgrammeApplicationsByCoordinator(principal.getName()));
		return "lecturerDeferrals";
	}

	@RequestMapping(value = "/lecturer/processed", method = RequestMethod.GET)
	public String processedDeferrals(Principal principal, ModelMap model) {
		requirePrincipal(principal);
		model.addAttribute("deferrals", deferralService.listProcessedDeferralDetailsByLecturer(principal.getName()));
		model.addAttribute("processedView", Boolean.TRUE);
		return "lecturerDeferrals";
	}

	/** Read-only grouped programme application for its programme coordinator (oversight). */
	@RequestMapping(value = "/lecturer/applications/group/{groupId}", method = RequestMethod.GET)
	public String programmeApplicationOversight(@PathVariable int groupId, Principal principal, ModelMap model) {
		requirePrincipal(principal);
		model.addAttribute("application", deferralService.getProgrammeApplicationForViewer(groupId));
		model.addAttribute("lecturerView", Boolean.TRUE);
		return "programmeApplicationDetail";
	}

	@RequestMapping(value = "/lecturer/profile", method = RequestMethod.GET)
	public String lecturerProfile(Principal principal, ModelMap model) {
		requirePrincipal(principal);
		Lecturer lecturer = lecturerService.getLecturer(principal.getName());
		model.addAttribute("lecturer", lecturer);
		model.addAttribute("assignedModules", moduleService.listModulesByLecturer(principal.getName()));
		List<Programme> coordinated = new ArrayList<Programme>();
		for (Programme programme : programmeService.listProgrammes()) {
			if (principal.getName().equals(programme.getCoordinatorId())) {
				coordinated.add(programme);
			}
		}
		model.addAttribute("coordinatedProgrammes", coordinated);
		return "lecturerProfile";
	}

	@RequestMapping(value = "/admin/dashboard", method = RequestMethod.GET)
	public String administratorDashboard() {
		return "administratorDashboard";
	}

	private void requirePrincipal(Principal principal) {
		if (principal == null || principal.getName() == null) {
			throw new AccessDeniedException("An authenticated account is required.");
		}
	}
}
