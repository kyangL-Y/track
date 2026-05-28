package com.projectpilot.service;

import com.projectpilot.entity.BaseHubBase;
import com.projectpilot.entity.BaseHubField;
import com.projectpilot.entity.BaseHubMember;
import com.projectpilot.entity.BaseHubRecord;
import com.projectpilot.entity.BaseHubRecordComment;
import com.projectpilot.entity.BaseHubTable;
import com.projectpilot.entity.BaseHubView;
import com.projectpilot.vo.BaseHubInviteCandidateVO;
import com.projectpilot.vo.BaseHubMemberVO;

import java.util.List;
import java.util.Map;

/**
 * BaseHub 平台服务。
 */
public interface BaseHubService {

    List<BaseHubBase> listBases(Long userId);

    BaseHubBase createBase(BaseHubBase payload, Long userId);

    Map<String, Object> getBaseWorkspace(Long baseId, Long userId);

    List<BaseHubTable> listTables(Long baseId, Long userId);

    BaseHubTable createTable(Long baseId, BaseHubTable payload, Long userId);

    Map<String, Object> getTableWorkspace(Long tableId, Long userId);

    List<BaseHubField> listFields(Long tableId, Long userId);

    BaseHubField createField(Long tableId, BaseHubField payload, Long userId);

    BaseHubField updateField(Long tableId, Long fieldId, BaseHubField payload, Long userId);

    void deleteField(Long tableId, Long fieldId, Long userId);

    List<BaseHubField> reorderFields(Long tableId, List<Long> fieldIds, Long userId);

    List<BaseHubRecord> listRecords(Long tableId, Long userId);

    BaseHubRecord createRecord(Long tableId, Map<String, Object> payload, Long userId);

    BaseHubRecord updateRecord(Long tableId, Long recordId, Map<String, Object> payload, Long userId);

    List<BaseHubRecord> batchUpdateRecords(Long tableId, Map<String, Object> payload, Long userId);

    void batchDeleteRecords(Long tableId, List<Long> recordIds, Long userId);

    List<BaseHubRecordComment> listRecordComments(Long tableId, Long recordId, Long userId);

    Map<Long, Map<String, Object>> getCommentSummary(Long tableId, Long userId);

    BaseHubRecordComment addRecordComment(Long tableId, Long recordId, Map<String, Object> payload, Long userId);

    BaseHubRecordComment replyRecordComment(Long commentId, Map<String, Object> payload, Long userId);

    void deleteRecordComment(Long commentId, Long userId);

    BaseHubView createView(Long tableId, BaseHubView payload, Long userId);

    BaseHubView updateViewConfig(Long viewId, Map<String, Object> payload, Long userId);

    List<BaseHubMemberVO> listMembers(Long baseId, Long userId);

    List<BaseHubInviteCandidateVO> searchInviteCandidates(Long baseId, String keyword, Long userId);

    BaseHubMember addMember(Long baseId, Map<String, Object> payload, Long userId);

    BaseHubMember updateMemberRole(Long baseId, Long memberId, Map<String, Object> payload, Long userId);

    void removeMember(Long baseId, Long memberId, Long userId);
}
