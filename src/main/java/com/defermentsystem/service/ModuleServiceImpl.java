package com.defermentsystem.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.defermentsystem.domain.Module;
import com.defermentsystem.exceptions.RecordInUseException;
import com.defermentsystem.repository.DeferralDAO;
import com.defermentsystem.repository.ModuleDAO;

@Service
@Transactional(readOnly = true)
public class ModuleServiceImpl implements ModuleService {

	@Autowired
	private ModuleDAO moduleDAO;
	@Autowired(required = false)
	private DeferralDAO deferralDAO;
	
	@Override
	public void setModuleDAO(ModuleDAO moduleDAO) {
		this.moduleDAO = moduleDAO;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void createModule(String moduleId, int crnNumber, String name,
			String lectId, String semesterId) {
		moduleDAO.createModule(moduleId, crnNumber, name, lectId, semesterId);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void updateModuleName(String id, int crn, String name) {
		moduleDAO.updateModuleName(id, crn, name);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void deleteModule(String moduleId, int crnNumber) {
		if (deferralDAO != null && deferralDAO.countDeferralsReferencingModule(moduleId) > 0) {
			throw new RecordInUseException("Module " + moduleId
					+ " has deferral applications. Their decision history must be preserved, so the module cannot be deleted.");
		}
		moduleDAO.deleteModule(moduleId, crnNumber);
	}

	@Override
	public List<Module> listArchivedModules() {
		return moduleDAO.listArchivedModules();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public boolean removeModule(String moduleId, int crnNumber) {
		if (deferralDAO != null && deferralDAO.countDeferralsReferencingModule(moduleId) > 0) {
			moduleDAO.setModuleArchived(moduleId, crnNumber, true);
			return true;
		}
		moduleDAO.deleteModule(moduleId, crnNumber);
		return false;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void restoreModule(String moduleId, int crnNumber) {
		moduleDAO.setModuleArchived(moduleId, crnNumber, false);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void updateModule(String moduleId, int crnNumber, String name, String lectId, String semesterId) {
		moduleDAO.updateModule(moduleId, crnNumber, name, lectId, semesterId);
	}

	@Override
	public Module getModuleByCrn(int crnNumber) {
		return moduleDAO.getModuleByCrn(crnNumber);

	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void createMultipleModules(List<Module> modules) {
		moduleDAO.createMultipleModules(modules);

	}

	@Override
	public Module getModule(String moduleId, int crnNumber) {
		return moduleDAO.getModule(moduleId, crnNumber);
	}

	@Override
	public Module getModuleByName(String name, int crnNumber) {
		return moduleDAO.getModuleByName(name, crnNumber);
	}

	@Override
	public List<Module> listStudentModules(String studId) {
		return moduleDAO.listStudentModules(studId);
	}

	@Override
	public List<Module> listModulesByLecturer(String lectId) {
		return moduleDAO.listModulesByLecturer(lectId);
	}

	@Override
	public List<Module> listModules() {
		return moduleDAO.listModules();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void registerStudentForModule(String studId, int crnNumber) {
		moduleDAO.registerStudentForModule(studId, crnNumber);

	}

	@Override
	public List<Module> listModulesByStudentId(String studId) {
		return moduleDAO.listModulesByStudentId(studId);
	}

	@Override
	public List<Module> listModulesById(String moduleId) {
		return moduleDAO.listModulesById(moduleId);
	}

}

