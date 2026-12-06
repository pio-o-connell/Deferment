package com.defermentsystem.domain.mappers;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Date;

import org.springframework.jdbc.core.RowMapper;

import com.defermentsystem.domain.Deferral;

@SuppressWarnings("rawtypes")
public class DeferralMapper implements RowMapper {

	@Override
	public Object mapRow(ResultSet rs, int rowNumber) throws SQLException {
		Deferral deferral = new Deferral();
		deferral.setDefId(rs.getInt("Def_ID"));
		deferral.setStudentId(rs.getString("Student_ID"));
		deferral.setLectId(rs.getString("Lect_ID"));
		deferral.setProgrammeId(rs.getString("Programme_ID"));
		deferral.setModuleId(rs.getString("Module_ID"));
		deferral.setApproval(rs.getString("Approved"));
		deferral.setDecisionLecturerId(rs.getString("Decision_Lect_ID"));
		deferral.setRejectionReason(rs.getString("Rejection_Reason"));
		deferral.setApplicationType(rs.getString("Application_Type"));
		int groupId = rs.getInt("Group_ID");
		deferral.setGroupId(rs.wasNull() ? null : Integer.valueOf(groupId));
		deferral.setCrn(rs.getInt("CRN"));
		deferral.setReason(rs.getString("Reason"));
		deferral.setSubmittedAt(date(rs.getTimestamp("Submitted_At")));
		deferral.setDocumentReceivedAt(date(rs.getTimestamp("Document_Received_At")));
		deferral.setDecisionAt(date(rs.getTimestamp("Decision_At")));
		deferral.setWithdrawnAt(date(rs.getTimestamp("Withdrawn_At")));
		deferral.setArchivedAt(date(rs.getTimestamp("Archived_At")));
		deferral.setArchivedBy(rs.getString("Archived_By"));
		return deferral;

	}

	static Date date(Timestamp timestamp) {
		return timestamp == null ? null : new Date(timestamp.getTime());
	}

}
