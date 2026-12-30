export type Day =
  'SUNDAY' | 'MONDAY' | 'TUESDAY' | 'WEDNESDAY' | 'THURSDAY' | 'FRIDAY' | 'SATURDAY';
export const ALL_DAYS: Day[] = [
  'SATURDAY',
  'SUNDAY',
  'MONDAY',
  'TUESDAY',
  'WEDNESDAY',
  'THURSDAY',
  'FRIDAY',
];
export type SectionStatus = 'OPEN' | 'CLOSED';

export interface ApiError {
  status: number;
  code: string;
  message: string;
  fieldErrors: { field: string; message: string }[];
  traceId?: string | null;
}

export interface Me {
  id: number;
  email: string | null;
  displayName: string | null;
  role: 'USER' | 'GUEST';
  planCount: number;
  admin?: boolean;
}

export interface Preferences {
  preferredStart: number | null;
  preferredEnd: number | null;
  daysOff: Day[];
  strictTimeWindow: boolean;
}

export interface Plan {
  id: number;
  name: string;
  university: string | null;
  term: string | null;
  workingDays: Day[];
  preferences: Preferences;
  courseCount: number;
  sample: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface PlanRequest {
  name: string;
  university: string | null;
  term: string | null;
  workingDays: Day[];
}

export interface Meeting {
  day: Day;
  startMinute: number;
  endMinute: number;
  location: string | null;
}

export interface Section {
  id?: number | null;
  sectionNumber: string;
  crn: string | null;
  instructor: string | null;
  status: SectionStatus;
  meetings: Meeting[];
  pickRank?: number | null;
}

export interface Course {
  id: number;
  planId: number;
  code: string;
  name: string;
  creditHours: number;
  included: boolean;
  sections: Section[];
}

export interface CourseRequest {
  code: string;
  name: string;
  creditHours: number;
  sections: Section[];
}

export interface Reason {
  code: string;
  message: string;
}

export interface ScoreComponent {
  factor: 'TIME_WINDOW' | 'DAYS_OFF' | 'GAPS' | 'COMPACTNESS';
  points: number;
  maxPoints: number;
  explanation: string;
}

export interface Score {
  total: number;
  components: ScoreComponent[];
}

export interface Stats {
  creditHours: number;
  courseCount: number;
  daysUsed: Day[];
  earliestStart: number | null;
  latestEnd: number | null;
  classMinutes: number;
  totalGapMinutes: number;
  longestGapMinutes: number;
}

export interface ScheduleSection {
  sectionId: number;
  courseId: number;
  courseCode: string;
  courseName: string;
  creditHours: number;
  sectionNumber: string;
  crn: string | null;
  instructor: string | null;
  status: SectionStatus;
  meetings: Meeting[];
}

export interface Diagnostics {
  truncated: boolean;
  reasons: Reason[];
}

export interface GeneratedSchedule {
  rank: number;
  signature: string;
  score: Score;
  stats: Stats;
  sections: ScheduleSection[];
}

export interface GenerateResponse {
  totalValid: number;
  returned: number;
  diagnostics: Diagnostics;
  schedules: GeneratedSchedule[];
}

export interface PreviewResponse {
  matchingSchedules: number;
  truncated: boolean;
  reasons: Reason[];
}

export interface SavedSchedule {
  id: number;
  planId: number;
  label: string;
  kind: 'PLANNED' | 'FINAL';
  selected: boolean;
  createdAt: string;
  score: Score;
  stats: Stats;
  sections: ScheduleSection[];
}

export type ItemStatus = 'PENDING' | 'NEEDS_ALTERNATIVE' | 'REGISTERED' | 'SKIPPED';

export interface RegistrationItem {
  id: number;
  position: number;
  status: ItemStatus;
  courseId: number | null;
  courseCode: string;
  courseName: string;
  creditHours: number;
  plannedSectionId: number | null;
  plannedSectionNumber: string | null;
  plannedCrn: string | null;
  finalSectionId: number | null;
  finalSectionNumber: string | null;
  finalCrn: string | null;
  alternativeTier: 'P1' | 'P2' | null;
  meetings: Meeting[];
}

export interface Progress {
  total: number;
  registered: number;
  skipped: number;
  remaining: number;
  registeredCredits: number;
  plannedCredits: number;
}

export interface RegistrationSession {
  id: number;
  planId: number;
  scheduleId: number | null;
  status: 'ACTIVE' | 'COMPLETED';
  startedAt: string;
  completedAt: string | null;
  currentItemId: number | null;
  progress: Progress;
  items: RegistrationItem[];
}

export interface Candidate {
  section: ScheduleSection;
  tier: 'P1' | 'P2';
  reasons: string[];
  affectedCourses: string[];
  score: number;
  backupRank: number | null;
}

export interface Alternatives {
  itemId: number;
  courseCode: string;
  tier: 'P1' | 'P2' | 'P3';
  summary: string;
  recommended: Candidate | null;
  candidates: Candidate[];
  rejected: { sectionNumber: string; crn: string | null; reason: string }[];
}

export interface CourseOutcome {
  courseCode: string;
  courseName: string;
  creditHours: number;
  status: ItemStatus;
  plannedSectionNumber: string | null;
  finalSectionNumber: string | null;
  finalCrn: string | null;
  alternativeTier: 'P1' | 'P2' | null;
  changedFromPlan: boolean;
}

export interface RegistrationSummary {
  sessionId: number;
  status: 'ACTIVE' | 'COMPLETED';
  progress: Progress;
  alternativesUsed: number;
  alternativesP1: number;
  alternativesP2: number;
  finalStats: Stats;
  courses: CourseOutcome[];
  finalScheduleId: number | null;
}

export interface CourseLoad {
  code: string;
  name: string;
  creditHours: number;
  sections: number;
  openSections: number;
}

export interface PlanDashboard {
  planId: number;
  planName: string;
  courseCount: number;
  sectionCount: number;
  openSections: number;
  closedSections: number;
  totalCreditHours: number;
  savedSchedules: number;
  selectedSchedule: SavedSchedule | null;
  activeSession: RegistrationSession | null;
  lastCompletedSession: RegistrationSummary | null;
  courses: CourseLoad[];
}

export interface MeetingDraft {
  day: Day;
  startMinute: number;
  endMinute: number;
  location: string | null;
}

export interface SectionDraft {
  sectionNumber: string | null;
  crn: string | null;
  instructor: string | null;
  status: SectionStatus;
  meetings: MeetingDraft[];
  fieldConfidence: Record<string, number>;
  missingFields: string[];
  sourceText?: string | null;
}

export interface CourseDraft {
  code: string | null;
  name: string | null;
  creditHours: number | null;
  sections: SectionDraft[];
  fieldConfidence: Record<string, number>;
  missingFields: string[];
  complete: boolean;
}

export interface OcrResult {
  courses: CourseDraft[];
  warnings: Reason[];
}
