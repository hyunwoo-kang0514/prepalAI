/*
 * AI-generated: written with Claude (Anthropic, Claude Opus 5.5 via claude.ai) on 2026-12-01,
 * reviewed by Hyunwoo Kang. See the README section "AI Documentation".
 */

package com.preppal.studymate;

import com.preppal.studymate.model.NewStudyGroup;
import com.preppal.studymate.model.RegisteredStudent;
import com.preppal.studymate.model.StudentRegistration;
import com.preppal.studymate.model.StudyGroup;
import com.preppal.studymate.model.StudyPreference;
import java.util.List;

/**
 * The StudyMate API as seen by a client: one method per documented endpoint.
 *
 * <p>The interface is stateless. Every authenticated call takes the caller's API key, so one
 * implementation can serve one user (a laptop client) or many users (a chat bot). Front ends
 * normally use {@link com.preppal.studymate.session.StudyMateSession} instead, which remembers
 * the current user's key.
 *
 * <p>Every method throws {@link StudyMateApiException} when the service answers with a non-2xx
 * status or cannot be reached.
 */
public interface StudyMateApi {

  /** GET /api/health. Returns the service's plain-text status. */
  String health();

  /** POST /api/students. No API key needed; the response contains the new key. */
  RegisteredStudent registerStudent(StudentRegistration registration);

  /** POST preference collection path. Creates or replaces the student's preference. */
  StudyPreference createPreference(String apiKey, StudyPreference preference);

  /** PUT preference item path. Overwrites the preference of the given student. */
  StudyPreference updatePreference(String apiKey, long studentDbId, StudyPreference preference);

  /** GET preference item path. */
  StudyPreference getPreference(String apiKey, long studentDbId);

  /** POST /api/groups. The creator becomes the first member. */
  StudyGroup createGroup(String apiKey, NewStudyGroup group);

  /** GET /api/find?studentId=. Up to three groups, best match first; empty if none. */
  List<StudyGroup> findCompatibleGroups(String apiKey, long studentDbId);

  /** POST /api/join. Idempotent: joining twice returns the unchanged group. */
  StudyGroup joinGroup(String apiKey, long studentDbId, long groupId);

  /** POST /api/leave. Idempotent: leaving twice returns the unchanged group. */
  StudyGroup leaveGroup(String apiKey, long studentDbId, long groupId);
}
