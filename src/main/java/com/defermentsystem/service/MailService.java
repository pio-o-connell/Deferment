package com.defermentsystem.service;

import org.springframework.stereotype.Service;

@Service
public interface MailService {
	public void sendProgrammeDeferralMail(String studentName, String studentId, String programmeId);
	public void sendModuleDeferralMail(String studentName,String studentId,String moduleId, int crnNumber);

	/** Tells a module lecturer that an application containing one of their modules has been submitted. */
	public void sendLecturerNotificationMail(com.defermentsystem.domain.LecturerNotification notification);
	
}

