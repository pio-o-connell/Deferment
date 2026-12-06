package com.defermentsystem.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.defermentsystem.domain.Programme;
import com.defermentsystem.exceptions.RecordInUseException;
import com.defermentsystem.repository.DeferralDAO;
import com.defermentsystem.repository.ProgrammeDAO;

@Service
@Transactional(readOnly = true)
public class ProgrammeServiceImpl implements ProgrammeService {

	@Autowired
	private ProgrammeDAO programmeDAO;
	@Autowired(required = false)
	private DeferralDAO deferralDAO;
	
	public void setProgrammeDAO(ProgrammeDAO programmeDAO){
		this.programmeDAO = programmeDAO;
	}
	
	@Override
	@Transactional(rollbackFor = Exception.class)
	public void createProgramme(String programmeId, int numYears,
			String coordinatorId, String startMonth) {
		programmeDAO.createProgramme(programmeId, numYears, coordinatorId, startMonth);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public List<Programme> deleteProgramme(String programmeId) {
		if (deferralDAO != null && programmeId != null && !programmeId.isEmpty()) {
			for (Programme programme : programmeDAO.listProgrammes()) {
				if (programme.getProgrammeId().startsWith(programmeId)
						&& deferralDAO.countDeferralsReferencingProgramme(programme.getProgrammeId()) > 0) {
					throw new RecordInUseException("Programme " + programme.getProgrammeId()
							+ " has deferral applications. Their decision history must be preserved, "
							+ "so the programme cannot be deleted.");
				}
			}
		}
		return programmeDAO.deleteProgramme(programmeId);
	}

	@Override
	public List<Programme> listArchivedProgrammes() {
		return programmeDAO.listArchivedProgrammes();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public boolean removeProgramme(String programmeId) {
		if (deferralDAO != null && programmeId != null && !programmeId.isEmpty()) {
			for (Programme programme : programmeDAO.listProgrammes()) {
				if (programme.getProgrammeId().startsWith(programmeId)
						&& deferralDAO.countDeferralsReferencingProgramme(programme.getProgrammeId()) > 0) {
					programmeDAO.setProgrammeArchived(programmeId, true);
					return true;
				}
			}
		}
		programmeDAO.deleteProgramme(programmeId);
		return false;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void restoreProgramme(String programmeId) {
		programmeDAO.setProgrammeArchived(programmeId, false);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void updateProgramme(String programmeId, int numYears, int progYear, String coordinatorId) {
		programmeDAO.updateProgramme(programmeId, numYears, progYear, coordinatorId);
	}

	@Override
	public String getStudentProgrammeId(String studId) {
		return programmeDAO.getStudentProgrammeId(studId);
	}

	@Override
	public List<Programme> listProgrammes() {
		return programmeDAO.listProgrammes();
	}

	@Override
	public Programme getProgramme(String progId) {
		return programmeDAO.getProgramme(progId);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Programme updateProgrammeCoordinator(String progId,
			String coordinatorId) {
		return programmeDAO.updateProgrammeCoordinator(progId, coordinatorId);
	}

}

