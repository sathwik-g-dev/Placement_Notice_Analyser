const byId = (id) => document.getElementById(id);
const fileInput = byId('noticeFile');
const dropzone = byId('dropzone');
const themeToggle = byId('themeToggle');

function setTheme(theme) {
  document.documentElement.setAttribute('data-theme', theme);
  if (document.body) {
    document.body.classList.toggle('dark-mode', theme === 'dark');
  }
  localStorage.setItem('noticewise_theme', theme);
  if (themeToggle) {
    themeToggle.textContent = theme === 'dark' ? '☀️ Light' : '🌙 Dark';
  }
}

// Default to dark mode as requested, but remember user choice
const savedTheme = localStorage.getItem('noticewise_theme') || 'dark';
setTheme(savedTheme);

if (themeToggle) {
  themeToggle.addEventListener('click', () => {
    const current = document.documentElement.getAttribute('data-theme') || 'light';
    setTheme(current === 'dark' ? 'light' : 'dark');
  });
}

let currentEvidence = [];
let currentReviewNotes = [];
let currentResumeText = localStorage.getItem('noticewise_resume_text') || '';
let lastAnalyzedText = '';

function splitList(value) {
  return value.split(',').map((item) => item.trim()).filter(Boolean);
}

function numericValue(id) {
  const value = byId(id).value.trim();
  if (value === '') return null;
  const num = Number(value);
  return Number.isFinite(num) ? num : null;
}

function showMessage(message, kind = '') {
  const node = byId('noticeStatus');
  node.textContent = message;
  node.className = `status-message ${kind}`;
}

const resumeInput = byId('resumeFile');
const resumeDropzone = byId('resumeDropzone');
const savedResumeWidget = byId('savedResumeWidget');
const savedResumeTitle = byId('savedResumeTitle');
const replaceResumeBtn = byId('replaceResumeBtn');

function updateResumeUI(fileName) {
  if (fileName) {
    if (savedResumeWidget) savedResumeWidget.style.display = 'flex';
    if (savedResumeTitle) savedResumeTitle.textContent = fileName;
    if (resumeDropzone) resumeDropzone.style.display = 'none';
  } else {
    if (savedResumeWidget) savedResumeWidget.style.display = 'none';
    if (resumeDropzone) resumeDropzone.style.display = 'flex';
  }
}

if (replaceResumeBtn) {
  replaceResumeBtn.addEventListener('click', () => {
    if (resumeDropzone) resumeDropzone.style.display = 'flex';
    if (savedResumeWidget) savedResumeWidget.style.display = 'none';
    if (resumeInput) resumeInput.click();
  });
}

async function initSavedResume() {
  const localName = localStorage.getItem('noticewise_resume_filename');
  if (localName) {
    updateResumeUI(localName);
  }
  try {
    const res = await fetch('/api/resume/current');
    if (res.ok) {
      const data = await res.json();
      if (data.hasResume && data.fileName) {
        localStorage.setItem('noticewise_resume_filename', data.fileName);
        updateResumeUI(data.fileName);
      }
    }
  } catch (ignored) {}
}

initSavedResume();

if (resumeInput) {
  resumeInput.addEventListener('change', async () => {
    const file = resumeInput.files?.[0];
    if (!file) return;
    byId('resumeFileName').textContent = file.name;
    showMessage('Scanning your resume for ATS keyword and project matching…');
    const body = new FormData();
    body.append('resume', file);
    try {
      const response = await fetch('/api/resume/upload', { method: 'POST', body });
      const data = await response.json();
      if (!response.ok) throw new Error(data.message || 'Could not parse resume.');

      currentResumeText = data.rawText || '';
      localStorage.setItem('noticewise_resume_text', currentResumeText);
      localStorage.setItem('noticewise_resume_filename', file.name);

      updateResumeUI(file.name);

      // Auto-fill profile fields from the parsed resume (only if the field is empty,
      // so we never overwrite something the student already typed).
      if (!byId('studentDegree').value.trim() && data.degree) {
        byId('studentDegree').value = data.degree;
      }
      if (!byId('studentYear').value.trim() && data.graduationYear) {
        byId('studentYear').value = data.graduationYear;
      }
      // Percentage/CGPA and Active Backlogs are intentionally NOT auto-filled from the resume.
      // Resumes often list multiple degrees (e.g. BCA + MCA) with different scores,
      // so we never guess — the student enters both manually to avoid wrong values.
      // Explicitly clear them on every resume upload so stale values never persist.
      byId('studentPercent').value = '';
      byId('studentBacklogs').value = '';

      if (!byId('studentSkills').value.trim() && data.skills && data.skills.length) {
        byId('studentSkills').value = data.skills.join(', ');
      }

      saveStudentProfile();
      showMessage(`Resume "${file.name}" uploaded! Degree, year, and skills were filled in from your resume. Please enter your percentage/CGPA and active backlogs manually before comparing.`, 'success');
    } catch (err) {
      showMessage(err.message, 'error');
    }
  });
}

if (resumeDropzone) {
  ['dragenter', 'dragover'].forEach((eventName) => resumeDropzone.addEventListener(eventName, (e) => {
    e.preventDefault();
    resumeDropzone.classList.add('dragover');
  }));
  ['dragleave', 'drop'].forEach((eventName) => resumeDropzone.addEventListener(eventName, (e) => {
    e.preventDefault();
    resumeDropzone.classList.remove('dragover');
  }));
  resumeDropzone.addEventListener('drop', (e) => {
    const file = e.dataTransfer?.files?.[0];
    if (!file) return;
    const transfer = new DataTransfer();
    transfer.items.add(file);
    resumeInput.files = transfer.files;
    resumeInput.dispatchEvent(new Event('change'));
  });
}

function clearRequirementFields() {
  byId('roleTitle').value = '';
  byId('degrees').value = '';
  byId('gradYear').value = '';
  byId('minPercent').value = '';
  byId('maxBacklogs').value = '';
  byId('roleSkills').value = '';
  currentEvidence = [];
  currentReviewNotes = [];
}

function populateRequirements(data) {
  byId('roleTitle').value = data.roleTitle || '';
  byId('degrees').value = (data.degrees || []).join(', ');
  byId('gradYear').value = data.graduationYear ?? '';
  byId('minPercent').value = data.minimumPercentage ?? '';
  byId('maxBacklogs').value = data.maximumActiveBacklogs ?? '';
  byId('roleSkills').value = (data.roleSkills || []).join(', ');
  currentEvidence = data.evidence || [];
  currentReviewNotes = data.reviewNotes || [];

  ['roleTitle', 'degrees', 'gradYear', 'minPercent', 'maxBacklogs', 'roleSkills'].forEach((id) => {
    const el = byId(id);
    if (el) {
      el.classList.add('field-updated');
      setTimeout(() => el.classList.remove('field-updated'), 1200);
    }
  });
}

fileInput.addEventListener('change', async () => {
  const file = fileInput.files?.[0];
  if (!file) return;
  byId('noticeText').value = '';
  byId('fileName').textContent = file.name;
  byId('resultPanel').hidden = true;
  showMessage('Reading the notice text…');
  const body = new FormData();
  body.append('file', file);
  try {
    const response = await fetch('/api/notices/analyze', { method: 'POST', body });
    const payload = await response.json();
    if (!response.ok) throw new Error(payload.message || 'Could not read this notice.');
    populateRequirements(payload.requirements);
    showMessage(`Read ${payload.pages} page${payload.pages === 1 ? '' : 's'}. Please review the suggested values and correct anything that looks wrong.`, 'success');
  } catch (error) {
    showMessage(error.message, 'error');
  }
});

async function analyzePastedNoticeText() {
  const text = byId('noticeText').value.trim();
  if (!text) {
    showMessage('Paste the job title and details from Superset first.', 'error');
    byId('noticeText').focus();
    return false;
  }
  byId('resultPanel').hidden = true;
  fileInput.value = '';
  byId('fileName').textContent = 'Pasted Superset listing';
  showMessage('Analyzing job details…');
  const button = byId('analyzePastedText');
  if (button) {
    button.disabled = true;
    button.textContent = 'Analyzing…';
  }
  try {
    const response = await fetch('/api/notices/analyze-text', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ text })
    });
    const payload = await response.json();
    if (!response.ok) throw new Error(payload.message || 'Could not analyze the pasted details.');
    populateRequirements(payload.requirements);
    lastAnalyzedText = text;
    const roleFound = payload.requirements.roleTitle || 'Job details';
    showMessage(`Analyzed "${roleFound}". Eligibility fields have been updated. Review and compare when ready!`, 'success');
    return true;
  } catch (error) {
    showMessage(error.message, 'error');
    return false;
  } finally {
    if (button) {
      button.disabled = false;
      button.textContent = 'Analyze pasted details';
    }
  }
}

let noticeInputTimer = null;
let currentAnalysisPromise = null;

byId('analyzePastedText').addEventListener('click', () => {
  currentAnalysisPromise = analyzePastedNoticeText();
});

const noticeTextArea = byId('noticeText');
if (noticeTextArea) {
  noticeTextArea.addEventListener('input', () => {
    byId('resultPanel').hidden = true;
    clearTimeout(noticeInputTimer);
    clearRequirementFields();
    showMessage('Reading newly pasted listing…', '');
    noticeInputTimer = setTimeout(() => {
      currentAnalysisPromise = analyzePastedNoticeText();
    }, 350);
  });

  noticeTextArea.addEventListener('paste', () => {
    byId('resultPanel').hidden = true;
    clearTimeout(noticeInputTimer);
    clearRequirementFields();
    showMessage('Pasting new notice… auto-extracting details…', '');
    noticeInputTimer = setTimeout(() => {
      currentAnalysisPromise = analyzePastedNoticeText();
    }, 60);
  });
}

['dragenter', 'dragover'].forEach((eventName) => dropzone.addEventListener(eventName, (event) => {
  event.preventDefault();
  dropzone.classList.add('dragover');
}));
['dragleave', 'drop'].forEach((eventName) => dropzone.addEventListener(eventName, (event) => {
  event.preventDefault();
  dropzone.classList.remove('dragover');
}));
dropzone.addEventListener('drop', (event) => {
  const file = event.dataTransfer?.files?.[0];
  if (!file) return;
  const transfer = new DataTransfer();
  transfer.items.add(file);
  fileInput.files = transfer.files;
  fileInput.dispatchEvent(new Event('change'));
});

byId('clearNotice').addEventListener('click', () => {
  byId('requirementsForm').reset();
  byId('noticeText').value = '';
  fileInput.value = '';
  byId('fileName').textContent = '';
  lastAnalyzedText = '';
  currentEvidence = [];
  currentReviewNotes = [];
  showMessage('');
  byId('resultPanel').hidden = true;
});

byId('loadExample').addEventListener('click', () => {
  fileInput.value = '';
  byId('noticeText').value = '';
  byId('fileName').textContent = 'Sample placement notice (example data)';
  populateRequirements({
    roleTitle: 'Graduate Software Engineer',
    degrees: ['MCA', 'B.Tech'],
    graduationYear: 2026,
    minimumPercentage: 65,
    maximumActiveBacklogs: 0,
    roleSkills: ['Java', 'SQL', 'Spring Boot', 'Git'],
    evidence: [
      { field: 'Degree', page: 1, excerpt: 'Eligible courses: MCA and B.Tech.' },
      { field: 'Graduation year', page: 1, excerpt: 'Students graduating in the 2026 batch may apply.' },
      { field: 'Minimum percentage', page: 1, excerpt: 'Minimum 65% overall in the qualifying degree.' },
      { field: 'Maximum active backlogs', page: 1, excerpt: 'Applicants must have no active backlogs.' },
      { field: 'Role skill', page: 1, excerpt: 'Working knowledge of Java, SQL, Spring Boot and Git is preferred.' }
    ],
    reviewNotes: ['This is example data for trying the workflow; it is not a real company notice.']
  });
  showMessage('Example requirements loaded. Review them, then compare with the sample student profile.', 'success');
  byId('studentDegree').value = 'MCA';
  byId('studentYear').value = '2026';
  byId('studentPercent').value = '70.49';
  byId('studentBacklogs').value = '0';
  byId('studentSkills').value = 'Java, SQL, Git';
  byId('resultPanel').hidden = true;
});

function getRequirements() {
  return {
    roleTitle: byId('roleTitle').value.trim(),
    degrees: splitList(byId('degrees').value),
    graduationYear: numericValue('gradYear'),
    minimumPercentage: numericValue('minPercent'),
    maximumActiveBacklogs: numericValue('maxBacklogs'),
    roleSkills: splitList(byId('roleSkills').value),
    evidence: currentEvidence,
    reviewNotes: currentReviewNotes
  };
}

function getProfile() {
  return {
    degree: byId('studentDegree').value.trim(),
    graduationYear: numericValue('studentYear'),
    percentage: numericValue('studentPercent'),
    activeBacklogs: numericValue('studentBacklogs'),
    skills: splitList(byId('studentSkills').value),
    resumeText: currentResumeText
  };
}

function saveStudentProfile() {
  const profile = {
    degree: byId('studentDegree').value.trim(),
    graduationYear: byId('studentYear').value.trim(),
    percentage: byId('studentPercent').value.trim(),
    activeBacklogs: byId('studentBacklogs').value.trim(),
    skills: byId('studentSkills').value.trim(),
    resumeText: currentResumeText
  };
  localStorage.setItem('noticewise_student_profile', JSON.stringify(profile));
}

function loadSavedStudentProfile() {
  const saved = localStorage.getItem('noticewise_student_profile');
  if (!saved) return;
  try {
    const profile = JSON.parse(saved);
    if (profile.degree) byId('studentDegree').value = profile.degree;
    if (profile.graduationYear) byId('studentYear').value = profile.graduationYear;
    // Percentage/CGPA and Active Backlogs are intentionally NOT restored from saved profile.
    // They must be entered manually every time to ensure accuracy for interview purposes.
    if (profile.skills) byId('studentSkills').value = profile.skills;
  } catch (error) {
    console.error('Could not load saved profile from localStorage', error);
  }
}

// Load saved profile as soon as the page loads
loadSavedStudentProfile();

function addText(parent, tag, text, className) {
  const node = document.createElement(tag);
  node.textContent = text;
  if (className) node.className = className;
  parent.appendChild(node);
  return node;
}

function displayResult(result, requirements) {
  const panel = byId('resultPanel');
  const statusInfo = {
    MATCHED: ['Looks like a match', 'MATCHED', 'badge-matched'],
    NEEDS_REVIEW: ['A few details need checking', 'NEEDS REVIEW', 'badge-review'],
    NOT_MATCHED: ['Some rules don’t match', 'NOT MATCHED', 'badge-failed']
  }[result.status];
  byId('resultTitle').textContent = statusInfo[0];
  byId('resultSummary').textContent = result.summary;
  const targetNameEl = byId('targetRoleName');
  if (targetNameEl) {
    targetNameEl.textContent = (requirements && requirements.roleTitle) ? requirements.roleTitle : 'Placement Drive';
  }
  const badge = byId('resultBadge');
  badge.textContent = statusInfo[1];
  badge.className = `result-badge ${statusInfo[2]}`;

  const checks = byId('checksList');
  checks.replaceChildren();
  result.checks.forEach((check) => {
    const row = document.createElement('div');
    row.className = 'check-row';
    const statusClass = check.status === 'PASS' ? 'pill-pass' : check.status === 'FAIL' ? 'pill-fail' : 'pill-review';
    addText(row, 'span', check.status, `check-pill ${statusClass}`);
    const copy = document.createElement('div');
    addText(copy, 'strong', check.requirement);
    addText(copy, 'span', check.detail);
    row.appendChild(copy);
    checks.appendChild(row);
  });

  const gaps = byId('gapsList');
  gaps.replaceChildren();
  if (result.skillGaps.length) result.skillGaps.forEach((skill) => addText(gaps, 'span', skill, 'skill-chip'));
  else addText(gaps, 'p', 'No listed role skills are missing from the skills you entered.', 'no-gaps');

  const notes = [...(result.reviewNotes || [])];
  const notePanel = byId('reviewNotes');
  notePanel.replaceChildren();
  if (notes.length) {
    addText(notePanel, 'strong', 'Review notes');
    const list = document.createElement('ul');
    notes.forEach((note) => addText(list, 'li', note));
    notePanel.appendChild(list);
    notePanel.hidden = false;
  } else notePanel.hidden = true;

  const rejectionList = byId('rejectionList');
  const rejectionSection = byId('rejectionReasons');
  rejectionList.replaceChildren();
  const failures = result.checks.filter(c => c.status === 'FAIL');
  if (failures.length) {
    failures.forEach((fail) => {
      const row = document.createElement('div');
      row.style.marginBottom = '6px';
      row.style.fontSize = '12px';
      row.style.color = 'var(--danger)';
      row.textContent = `• ${fail.requirement}: ${fail.detail}`;
      rejectionList.appendChild(row);
    });
    rejectionSection.hidden = false;
  } else {
    rejectionSection.hidden = true;
  }

  const auditSection = byId('resumeAuditSection');
  if (result.audit && auditSection) {
    const scoreBadge = byId('atsScoreBadge');
    if (scoreBadge) scoreBadge.textContent = `${result.audit.matchPercentage}% ATS MATCH`;

    const shortlistBadge = byId('shortlistBadge');
    if (shortlistBadge) {
      const likelihood = result.audit.shortlistLikelihood;
      shortlistBadge.textContent = likelihood === 'HIGH' ? 'HIGH PROBABILITY' : likelihood === 'MODERATE' ? 'MODERATE PROBABILITY' : 'LOW PROBABILITY';
      shortlistBadge.className = `result-badge ${likelihood === 'HIGH' ? 'badge-matched' : likelihood === 'MODERATE' ? 'badge-review' : 'badge-failed'}`;
    }

    const rationale = byId('shortlistRationale');
    if (rationale) rationale.textContent = result.audit.likelihoodRationale;

    const alertsList = byId('stackAlertsList');
    if (alertsList) {
      alertsList.replaceChildren();
      if (result.audit.alerts && result.audit.alerts.length) {
        result.audit.alerts.forEach((alert) => {
          const item = document.createElement('div');
          item.style.padding = '8px 11px';
          item.style.background = 'var(--gold-soft)';
          item.style.border = '1px solid var(--gold)';
          item.style.borderRadius = '6px';
          item.style.fontSize = '11px';
          item.style.color = 'var(--gold-text)';
          item.textContent = alert;
          alertsList.appendChild(item);
        });
      }
    }

    const actionList = byId('actionItemsList');
    if (actionList) {
      actionList.replaceChildren();
      if (result.audit.actionItems && result.audit.actionItems.length) {
        const heading = document.createElement('strong');
        heading.style.fontSize = '11px';
        heading.style.display = 'block';
        heading.style.marginBottom = '4px';
        heading.style.color = 'var(--ink)';
        heading.textContent = 'Action items before applying:';
        actionList.appendChild(heading);
        result.audit.actionItems.forEach((act) => {
          const row = document.createElement('div');
          row.style.fontSize = '11px';
          row.style.lineHeight = '1.45';
          row.style.color = 'var(--muted)';
          row.textContent = `• ${act}`;
          actionList.appendChild(row);
        });
      }
    }
    auditSection.hidden = false;
  } else if (auditSection) {
    auditSection.hidden = true;
  }

  panel.hidden = false;
  panel.scrollIntoView({ behavior: 'smooth', block: 'start' });
}

byId('profileForm').addEventListener('submit', async (event) => {
  event.preventDefault();

  if (currentAnalysisPromise) {
    await currentAnalysisPromise;
  }

  const pastedText = byId('noticeText').value.trim();
  if (pastedText && pastedText !== lastAnalyzedText) {
    currentAnalysisPromise = analyzePastedNoticeText();
    const ok = await currentAnalysisPromise;
    if (!ok) return;
  }
  const requirements = getRequirements();
  const profile = getProfile();

  // CGPA/percentage and active backlogs must be entered manually — never auto-guessed from resume.
  // If either is empty, block comparison so the student provides accurate values.
  if (profile.percentage == null || profile.activeBacklogs == null) {
    showMessage('Please enter your Percentage/CGPA and Active Backlogs manually before comparing.', 'error');
    if (profile.percentage == null) byId('studentPercent').focus();
    else byId('studentBacklogs').focus();
    return;
  }

  saveStudentProfile();
  if (!requirements.degrees.length && requirements.graduationYear == null && requirements.minimumPercentage == null && requirements.maximumActiveBacklogs == null && !requirements.roleSkills.length && !requirements.roleTitle) {
    showMessage('Add or paste job details (role, skills, or eligibility rules) before comparing.', 'error');
    byId('roleTitle').focus();
    return;
  }
  const button = event.submitter;
  button.disabled = true;
  button.textContent = 'Comparing…';
  try {
    const response = await fetch('/api/evaluate', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ requirements, profile })
    });
    const result = await response.json();
    if (!response.ok) throw new Error(result.message || 'Could not compare these details.');
    displayResult(result, requirements);
    loadHistory();
  } catch (error) {
    showMessage(error.message, 'error');
  } finally {
    button.disabled = false;
    button.innerHTML = 'Compare my profile <span aria-hidden="true">↗</span>';
  }
});

const clearProfileBtn = byId('clearProfile');
if (clearProfileBtn) {
  clearProfileBtn.addEventListener('click', () => {
    localStorage.removeItem('noticewise_student_profile');
    byId('profileForm').reset();
    const hint = byId('profileSavedHint');
    if (hint) {
      hint.textContent = 'Profile cleared';
      setTimeout(() => { hint.textContent = 'Saved on this browser'; }, 2000);
    }
  });
}

async function loadHistory() {
  const container = byId('historyList');
  if (!container) return;
  try {
    const res = await fetch('/api/history');
    if (!res.ok) return;
    const history = await res.json();
    if (!history.length) {
      container.innerHTML = '<p class="muted">No placement drives analyzed yet. Test a notice above to record your history.</p>';
      return;
    }
    container.replaceChildren();
    history.forEach((item) => {
      const row = document.createElement('div');
      row.className = 'check-row';
      const statusClass = item.status === 'MATCHED' ? 'pill-pass' : item.status === 'NOT_MATCHED' ? 'pill-fail' : 'pill-review';
      const badge = document.createElement('span');
      badge.textContent = item.status === 'MATCHED' ? 'PASS' : item.status === 'NOT_MATCHED' ? 'FAIL' : 'REVIEW';
      badge.className = `check-pill ${statusClass}`;
      row.appendChild(badge);

      const copy = document.createElement('div');
      const titleRow = document.createElement('div');
      titleRow.style.display = 'flex';
      titleRow.style.justifyContent = 'space-between';
      titleRow.style.alignItems = 'center';

      const strong = document.createElement('strong');
      strong.textContent = item.roleTitle || 'Placement Drive';
      const time = document.createElement('span');
      time.className = 'muted';
      time.style.fontSize = '10px';
      time.textContent = item.evaluatedAt || '';

      titleRow.appendChild(strong);
      titleRow.appendChild(time);
      copy.appendChild(titleRow);

      const summary = document.createElement('span');
      summary.textContent = item.summary;
      copy.appendChild(summary);

      if (item.skillGaps) {
        const gapSpan = document.createElement('span');
        gapSpan.style.display = 'block';
        gapSpan.style.marginTop = '4px';
        gapSpan.style.fontSize = '10px';
        gapSpan.style.color = '#9a7130';
        gapSpan.textContent = `Skills to prep: ${item.skillGaps}`;
        copy.appendChild(gapSpan);
      }

      row.appendChild(copy);
      container.appendChild(row);
    });
  } catch (err) {
    console.error('Could not load evaluation history', err);
  }
}

loadHistory();

const clearHistoryBtn = byId('clearHistoryBtn');
if (clearHistoryBtn) {
  clearHistoryBtn.addEventListener('click', async () => {
    if (!confirm('Clear all saved placement history?')) return;
    try {
      await fetch('/api/history', { method: 'DELETE' });
      loadHistory();
    } catch (err) {
      console.error('Could not clear history', err);
    }
  });
}
