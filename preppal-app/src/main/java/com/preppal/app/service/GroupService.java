package com.preppal.app.service;
import com.preppal.studymate.model.StudyGroup;
import org.springframework.stereotype.Service;
import java.util.List;
import com.preppal.app.dto.SearchForm;                     // 화면이 보내는 조건
import com.preppal.studymate.session.StudyMateSession;     // 래퍼의 세션

@Service
public class GroupService {

    public final StudyMateSession session;

    public GroupService(StudyMateSession session) {
        this.session = session;

    }

    /** Saves the conditions as the preference, then asks StudyMate for compatible groups. */
    public List<StudyGroup> findCompatibleGroups(SearchForm form) {
        session.savePreference(form.course(), form.meetingMode(), form.groupSize(),
                form.studyStyles(), form.times());
        return session.findGroups();
    }

    /**
    public StudyGroup joinStudyGroup(long groupId) {
        return session.join(groupId);
    }


}
