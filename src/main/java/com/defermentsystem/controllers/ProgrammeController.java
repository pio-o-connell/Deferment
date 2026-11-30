package com.defermentsystem.controllers;

import java.util.ArrayList;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import com.defermentsystem.domain.Deferral;
import com.defermentsystem.domain.Lecturer;
import com.defermentsystem.domain.Programme;
import com.defermentsystem.domain.Student;
import com.defermentsystem.service.DeferralService;
import com.defermentsystem.service.LecturerService;
import com.defermentsystem.service.ProgrammeService;
import com.defermentsystem.service.StudentService;


@Controller
@RequestMapping("/admin/programme")
public class ProgrammeController {

	/** The programmeDAO autowired by type. */
	@Autowired
	ProgrammeService programmeService;
	@Autowired
	LecturerService lecturerService;
	@Autowired
	StudentService studentService;
	@Autowired
	DeferralService deferralService;

	
	@RequestMapping(value="/listall",method=RequestMethod.GET)
	public String listAll(ModelMap model){
		List<Programme> progList = programmeService.listProgrammes();//implementing class queries database
		model.addAttribute("programmes", progList);//add this info to model to display in jsp with attribute programmes
		model.addAttribute("message", "List of all programmes");
		return "displayProgrammes";//return a view name displayProgrammes
	}

	
	@RequestMapping(value= "/display/id/{id}", method = RequestMethod.GET)
	public String displayProgrammeById(@PathVariable String id, ModelMap model){
		Programme programme = programmeService.getProgramme(id);
		model.addAttribute("message", "Programme "+ id );
		model.addAttribute("programmeId", programme.getProgrammeId());
		model.addAttribute("numYears", programme.getNumYears());
		model.addAttribute("coordinatorId", programme.getCoordinatorId());
		model.addAttribute("progYear", programme.getProgYear());

		ArrayList<Deferral> deferralList = new ArrayList<Deferral>();
		try {
			List<Deferral> deferralDBList = deferralService.listDeferralsByProgramme(id);
			for(Deferral deferral: deferralDBList){
				deferralList.add(deferral);
			}
		} catch (Exception e) {
			System.out.println("No deferrals");
			
		} 
		model.addAttribute("deferrals",deferralList);

		return "displayProgramme";
	}



	@RequestMapping(value="/delete/{programmeId}",method=RequestMethod.POST)
	public String delete(@PathVariable String programmeId,ModelMap model){
		List<Programme> progList =programmeService.deleteProgramme(programmeId);
		model.addAttribute("programmes", progList);
		model.addAttribute("message", "Programme list after deleting programme Id "+programmeId);
		return "displayProgrammes";
	}

	
	@RequestMapping(value="/addNew",method=RequestMethod.GET)
	public String addNewProgramme(ModelMap model){
		List<Lecturer> listLecturers = lecturerService.listLecturers();
		model.addAttribute("coordinatorList",listLecturers );
		model.addAttribute("newProgramme", new Programme());//add this new blank Programme instance to model
		return "newProgramme";//passing logical view name and model
	}

	
	@RequestMapping(value="/addProg",method=RequestMethod.POST)
	public String displayNewProgramme(@ModelAttribute("newProgramme")  @Valid  Programme newProgramme,BindingResult result, ModelMap model){//a new Programme with key newProgramme passed back

		if(result.hasErrors())
			return "newProgramme";

		model.addAttribute("programmeId",newProgramme.getProgrammeId());//add attribute from getProgrammeId() of newProgramme passed back to key programmeId
		model.addAttribute("numYears",newProgramme.getNumYears());//add attribute from getNumYears() of newProgramme passed back to key numYears
		model.addAttribute("coordinatorId",newProgramme.getCoordinatorId());//add attribute from getCoordinatorId() of newProgramme passed back to key coordinatorId
		model.addAttribute("progYear",newProgramme.getProgYear());//add attribute fromgetProgYear() of newProgramme passed back to key progYear
		//model.addAttribute("message", "A new programme has been created shown below");
		String jan="Jan";//since new Programmme will begin in Jan 
		try{
			programmeService.createProgramme(newProgramme.getProgrammeId(), newProgramme.getNumYears(),
					newProgramme.getCoordinatorId(), jan);//all attributes passed back added to overloaded constructor to create a new instance of programme
			model.addAttribute("message", "Programme " + newProgramme.getProgrammeId()+ " has been added");
			model.addAttribute("programmes", programmeService.listProgrammes());
		}catch(Exception e ){
			model.addAttribute("message", "Creation of new programme failed.");
			model.addAttribute("programmes", programmeService.listProgrammes());
			
		}

		return "displayProgrammes";//passing logical view name and model
	}

	
	@RequestMapping(value="/remove",method=RequestMethod.GET)
	public String removeProgramme(ModelMap model){
		model.addAttribute("removeProgramme", new Programme());//add this new blank Programme instance to model
		return "removeProgramme";//passing logical view name and model
	}

	
	@RequestMapping(value="/deleteProg",method=RequestMethod.POST)
	public String deleteProgramme(@ModelAttribute("removeProgramme")   Programme removeProgramme, ModelMap model){//the  Programme with key removeProgramme passed back 
		model.addAttribute("deletedProg", removeProgramme.getProgrammeId());//add attribute from getProgrammeId() of removeProgramme passed back to key deletedProg

		try{
			//programmeDAO.deleteProgramme(removeProgramme.getProgrammeId());//passing value retreived back to be deleted
			List<Programme> progList =programmeService.deleteProgramme(removeProgramme.getProgrammeId());//get list of programmes after the delete action
			model.addAttribute("programmes", progList);//adding list of programmes to model
			model.addAttribute("message", "Programme list after deleting "+removeProgramme.getProgrammeId());
			if(!(removeProgramme.getProgrammeId().length()==11))
				model.addAttribute("message", "No programme deleted as none selected");
			//return "displayProgAfterDelete";//passing logical view name and model
			return "displayProgrammes";//passing logical view name and model

		}catch(Exception e ){
			
		}
		return null;
	}

	
	@RequestMapping(value="/ofStudent",method=RequestMethod.GET)
	public String getStudentsProgrammeForm(ModelMap model){
		List<Student> studentIdList = studentService.listStudents();
		model.addAttribute("studentIdList", studentIdList);
		model.addAttribute("progOfStudent", new Student());
		return "studentsProgForm";

	}


	@RequestMapping(value="/studentsProg",method=RequestMethod.POST)
	public String getStudentsProgramme(@ModelAttribute("progOfStudent")Student student, ModelMap model){//the  Programme with key removeProgramme passed back 
		model.addAttribute("studentId", student.getStudentId());//add attribute from getProgrammeId() of removeProgramme passed back to key deletedProg

		try{
			String studentsProgId = programmeService.getStudentProgrammeId( student.getStudentId());
			Programme studentsProg = programmeService.getProgramme(studentsProgId);
			model.addAttribute("programmeId",studentsProg.getProgrammeId());//add attribute from getProgrammeId() of newProgramme passed back to key programmeId
			model.addAttribute("numYears",studentsProg.getNumYears());//add attribute from getNumYears() of newProgramme passed back to key numYears
			model.addAttribute("coordinatorId",studentsProg.getCoordinatorId());//add attribute from getCoordinatorId() of newProgramme passed back to key coordinatorId
			model.addAttribute("progYear",studentsProg.getProgYear());//add attribute fromgetProgYear() of newProgramme passed back to key progYear
			model.addAttribute("message","Programme of student with Id "+student.getStudentId());
			//model.addAttribute("studentsProg", studentsProg);
			//return "displayStudentsProgramme";
			return "displayProgramme";

		}catch(Exception e ){
			

		}
		return null;
	}


	@RequestMapping(value="/details",method=RequestMethod.GET)
	public String progDetailsForm(ModelMap model){
		List<Programme> progList = programmeService.listProgrammes();//implementing class queries database
		model.addAttribute("programmes", progList);//add this info to model to display in jsp with attribute programmes
		model.addAttribute("aProgramme", new Programme());
		return "aProgForm";
	}

	
	@RequestMapping(value="/displayAProg",method=RequestMethod.POST)
	public String getAProgramme(@ModelAttribute("aProgramme")Programme aProgramme, ModelMap model){//the  Programme with key removeProgramme passed back 

		try{

			Programme theProgramme = programmeService.getProgramme(aProgramme.getProgrammeId());
			model.addAttribute("programmeId",theProgramme.getProgrammeId());//add attribute from getProgrammeId() of newProgramme passed back to key programmeId
			model.addAttribute("numYears",theProgramme.getNumYears());//add attribute from getNumYears() of newProgramme passed back to key numYears
			model.addAttribute("coordinatorId",theProgramme.getCoordinatorId());//add attribute from getCoordinatorId() of newProgramme passed back to key coordinatorId
			model.addAttribute("progYear",theProgramme.getProgYear());//add attribute fromgetProgYear() of newProgramme passed back to key progYear
			model.addAttribute("message", "Details of Programme "+theProgramme.getProgrammeId()+" shown below");

			return "displayProgramme";

		}catch(Exception e ){
			

		}
		return null;
	}
	
	@RequestMapping(value="/modifyProg",method=RequestMethod.GET)
	public String modifyProgDetailsForm(ModelMap model){
		model.addAttribute("aProgToModify", new Programme());
		return "aModifyProgForm";
	}
	
	@RequestMapping(value="/displayAProgToModify",method=RequestMethod.POST)
	public String getAProgrammeToModify(@ModelAttribute("aProgToModify")Programme aProgramme, ModelMap model){//the  Programme with key removeProgramme passed back 

		try{

			Programme theProgramme = programmeService.getProgramme(aProgramme.getProgrammeId());
			model.addAttribute("programmeId",theProgramme.getProgrammeId());//add attribute from getProgrammeId() of newProgramme passed back to key programmeId
			model.addAttribute("numYears",theProgramme.getNumYears());//add attribute from getNumYears() of newProgramme passed back to key numYears
			model.addAttribute("coordinatorId",theProgramme.getCoordinatorId());//add attribute from getCoordinatorId() of newProgramme passed back to key coordinatorId
			model.addAttribute("progYear",theProgramme.getProgYear());//add attribute fromgetProgYear() of newProgramme passed back to key progYear
			model.addAttribute("modifiedProg",new Programme());

			return "displayTheProgrammeToModify";

		}catch(Exception e ){
			

		}
		return null;
	}


	@RequestMapping(value="/modifiedProg",method=RequestMethod.POST)
	public String displayModifiedProgramme(@ModelAttribute("modifiedProg")Programme modifiedProgramme, ModelMap model){//a new Programme with key newProgramme passed back 
		model.addAttribute("programmeId",modifiedProgramme.getProgrammeId());//add attribute from getProgrammeId() of newProgramme passed back to key programmeId
		model.addAttribute("numYears",modifiedProgramme.getNumYears());//add attribute from getNumYears() of newProgramme passed back to key numYears
		model.addAttribute("coordinatorId",modifiedProgramme.getCoordinatorId());//add attribute from getCoordinatorId() of newProgramme passed back to key coordinatorId
		model.addAttribute("progYear",modifiedProgramme.getProgYear());//add attribute fromgetProgYear() of newProgramme passed back to key progYear
		model.addAttribute("message", "Programme you Modified with Id "+modifiedProgramme.getProgrammeId());
		String jan="Jan";//since new Programmme will begin in Jan 
		try{
			programmeService.updateProgrammeCoordinator( modifiedProgramme.getCoordinatorId(),modifiedProgramme.getProgrammeId());
		}catch(Exception e ){
			

		}

		return "displayProgramme";//passing logical view name and model
	}

	
	@RequestMapping(value="/modifyProgBtn/{programmeId}",method=RequestMethod.GET)
	public String modifyButton(@PathVariable String programmeId,ModelMap model){
		try{

			Programme theProgramme = programmeService.getProgramme(programmeId);
			List<Lecturer> listLecturers = lecturerService.listLecturers();
			model.addAttribute("coordinatorList",listLecturers );
			model.addAttribute("programmeId",theProgramme.getProgrammeId());//add attribute from getProgrammeId() of newProgramme passed back to key programmeId
			model.addAttribute("numYears",theProgramme.getNumYears());//add attribute from getNumYears() of newProgramme passed back to key numYears
			model.addAttribute("coordinatorId",theProgramme.getCoordinatorId());//add attribute from getCoordinatorId() of newProgramme passed back to key coordinatorId
			model.addAttribute("progYear",theProgramme.getProgYear());//add attribute fromgetProgYear() of newProgramme passed back to key progYear
			model.addAttribute("programme", new Programme());
			model.addAttribute("message", "The programme can now be modified");

		}catch(Exception e ){
			

		}
		/*return "displayTheProgrammeToModify";*/
		return "displayTheProgrammeToModifyWithButton";
	}

	
	@RequestMapping(value="/modify/programmeId/{programmeId}/coordinatorId/{coordinatorId}",method=RequestMethod.GET)
	public String displayModifiedProgrammeByButton(@PathVariable String programmeId,@PathVariable String coordinatorId, ModelMap model){

		programmeService.updateProgrammeCoordinator( coordinatorId,programmeId);
		model.addAttribute("message", "Programme " + programmeId+ " now has coordinator "+ coordinatorId);
		List<Programme> progList =programmeService.deleteProgramme(programmeId);
		model.addAttribute("programmes", progList);

		return "displayProgrammes";//passing logical view name and model


	}






}


