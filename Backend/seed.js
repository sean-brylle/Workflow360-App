// Generates db.json with demo data. All dates are relative to "now", so there is always
// an overdue task, a task due today, etc. when you demo the app.
//   node seed.js              -> (re)creates db.json
//   node seed.js --if-missing -> creates it only when it doesn't exist (used by "npm start")
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

const DB_PATH = path.join(__dirname, 'db.json');
if (process.argv.includes('--if-missing') && fs.existsSync(DB_PATH)) {
  console.log('db.json already exists - keeping it. Run "npm run reset" to regenerate it.');
  process.exit(0);
}

const DAY = 24 * 60 * 60 * 1000;
const now = Date.now();
const sha256 = (text) => crypto.createHash('sha256').update(text).digest('hex');

// A moment on a day offset from today (e.g. -2 = two days ago) at a given hour.
const dayAt = (offsetDays, hour) => {
  const d = new Date(now + offsetDays * DAY);
  d.setHours(hour, 0, 0, 0);
  return d.getTime();
};
// End of a day (23:59:59) - how due dates are stored.
const dueEnd = (offsetDays) => {
  const d = new Date(now + offsetDays * DAY);
  d.setHours(23, 59, 59, 0);
  return d.getTime();
};

const employees = [
  { id: 'emp-1', fullName: 'Maya Chen', email: 'maya.chen@workflow360.demo', role: 'MANAGER',
    department: 'Operations', jobTitle: 'Operations Manager', passwordHash: sha256('Manager@123') },
  { id: 'emp-2', fullName: 'Daniel Okafor', email: 'daniel.okafor@workflow360.demo', role: 'EMPLOYEE',
    department: 'Engineering', jobTitle: 'Software Developer', passwordHash: sha256('Employee@123') },
  { id: 'emp-3', fullName: 'Priya Nair', email: 'priya.nair@workflow360.demo', role: 'EMPLOYEE',
    department: 'Marketing', jobTitle: 'Marketing Specialist', passwordHash: sha256('Employee@123') },
  { id: 'emp-4', fullName: 'Lucas Moreau', email: 'lucas.moreau@workflow360.demo', role: 'EMPLOYEE',
    department: 'Finance', jobTitle: 'Financial Analyst', passwordHash: sha256('Employee@123') }
];

const mkTask = (id, title, description, priority, status, assigneeId, dueOffset, progress,
                createdOffset, completedOffset = null) => ({
  id, title, description, priority, status, assigneeId,
  createdById: 'emp-1',
  dueDate: dueEnd(dueOffset),
  progress,
  completedAt: completedOffset === null ? null : dayAt(completedOffset, 15),
  createdAt: dayAt(createdOffset, 9),
  updatedAt: completedOffset === null ? dayAt(-1, 11) : dayAt(completedOffset, 15)
});

const tasks = [
  mkTask('task-1', 'Prepare Q4 budget summary', 'Consolidate department budgets into a one-page summary for leadership.', 'HIGH', 'IN_PROGRESS', 'emp-4', 2, 60, -8),
  mkTask('task-2', 'Fix login timeout bug', 'Users on slow networks are logged out during sign-in. Reproduce, fix and add a retry.', 'CRITICAL', 'IN_PROGRESS', 'emp-2', -1, 40, -10),
  mkTask('task-3', 'Design holiday campaign banners', 'Create three banner sizes for the year-end campaign.', 'MEDIUM', 'TODO', 'emp-3', 5, 0, -2),
  mkTask('task-4', 'Update onboarding checklist', 'Refresh the new-hire checklist with the current tools and contacts.', 'LOW', 'TODO', 'emp-4', 10, 0, -1),
  mkTask('task-5', 'Client presentation deck', 'Finish the slides for Thursday\'s client review.', 'HIGH', 'PENDING_APPROVAL', 'emp-3', 1, 100, -9),
  mkTask('task-6', 'Migrate API docs to new portal', 'Move all endpoint documentation to the new developer portal.', 'MEDIUM', 'COMPLETED', 'emp-2', -3, 100, -14, -4),
  mkTask('task-7', 'Reconcile vendor invoices', 'Match November vendor invoices against purchase orders.', 'HIGH', 'TODO', 'emp-4', -2, 0, -7),
  mkTask('task-8', 'Security patch review', 'Review and approve the monthly dependency security patches.', 'HIGH', 'PENDING_APPROVAL', 'emp-2', 0, 100, -6),
  mkTask('task-9', 'Social media content calendar', 'Plan two weeks of posts across all channels.', 'LOW', 'COMPLETED', 'emp-3', -1, 100, -12, -2),
  mkTask('task-10', 'Quarterly team survey analysis', 'Summarise survey results and highlight three action items.', 'MEDIUM', 'COMPLETED', 'emp-4', -5, 100, -15, -6),
  mkTask('task-11', 'Set up staging server', 'Provision the staging environment and document access.', 'MEDIUM', 'COMPLETED', 'emp-2', -1, 100, -11, -1)
];

const comments = [
  { id: 'cmt-1', taskId: 'task-2', authorId: 'emp-1', text: 'This is blocking the demo, please prioritise.', createdAt: dayAt(-3, 10) },
  { id: 'cmt-2', taskId: 'task-2', authorId: 'emp-2', text: 'Reproduced it on a throttled connection. Working on a fix.', createdAt: dayAt(-3, 14) },
  { id: 'cmt-3', taskId: 'task-1', authorId: 'emp-4', text: 'Marketing and Engineering figures are in; waiting on Operations.', createdAt: dayAt(-1, 16) }
];

const approvals = [
  { id: 'appr-1', taskId: 'task-2', actorId: 'emp-2', decision: 'SUBMITTED', feedback: '', createdAt: dayAt(-3, 16) },
  { id: 'appr-2', taskId: 'task-2', actorId: 'emp-1', decision: 'REJECTED',
    feedback: 'The timeout still reproduces on slow networks. Please add retry handling and re-test.', createdAt: dayAt(-2, 9) },
  { id: 'appr-3', taskId: 'task-6', actorId: 'emp-2', decision: 'SUBMITTED', feedback: '', createdAt: dayAt(-5, 11) },
  { id: 'appr-4', taskId: 'task-6', actorId: 'emp-1', decision: 'APPROVED', feedback: 'Looks great, thanks.', createdAt: dayAt(-4, 15) },
  { id: 'appr-5', taskId: 'task-5', actorId: 'emp-3', decision: 'SUBMITTED', feedback: '', createdAt: dayAt(-1, 16) },
  { id: 'appr-6', taskId: 'task-8', actorId: 'emp-2', decision: 'SUBMITTED', feedback: '', createdAt: dayAt(-1, 17) }
];

const announcements = [
  { id: 'ann-1', title: 'Year-end deadlines', isImportant: true, authorId: 'emp-1',
    body: 'All expense reports and open approvals must be completed before the holiday break. Please review your task lists this week.',
    createdAt: dayAt(-1, 9) },
  { id: 'ann-2', title: 'New expense policy', isImportant: false, authorId: 'emp-1',
    body: 'Starting next month, expenses above $500 need manager pre-approval.', createdAt: dayAt(-4, 13) },
  { id: 'ann-3', title: 'Team town hall on Friday', isImportant: false, authorId: 'emp-1',
    body: 'Join us at 2 PM for the quarterly update and Q&A.', createdAt: dayAt(-6, 10) }
];

const notifications = [
  { id: 'notif-1', recipientId: 'emp-1', type: 'TASK_SUBMITTED', message: 'Priya Nair submitted "Client presentation deck" for approval.',
    relatedTaskId: 'task-5', isRead: false, createdAt: dayAt(-1, 16) },
  { id: 'notif-2', recipientId: 'emp-1', type: 'TASK_SUBMITTED', message: 'Daniel Okafor submitted "Security patch review" for approval.',
    relatedTaskId: 'task-8', isRead: false, createdAt: dayAt(-1, 17) },
  { id: 'notif-3', recipientId: 'emp-2', type: 'TASK_REJECTED', message: '"Fix login timeout bug" was rejected. Check the feedback and resubmit.',
    relatedTaskId: 'task-2', isRead: false, createdAt: dayAt(-2, 9) },
  { id: 'notif-4', recipientId: 'emp-2', type: 'TASK_OVERDUE', message: '"Fix login timeout bug" is overdue.',
    relatedTaskId: 'task-2', isRead: false, createdAt: dayAt(0, 8) },
  { id: 'notif-5', recipientId: 'emp-4', type: 'TASK_OVERDUE', message: '"Reconcile vendor invoices" is overdue.',
    relatedTaskId: 'task-7', isRead: false, createdAt: dayAt(0, 8) },
  { id: 'notif-6', recipientId: 'emp-3', type: 'TASK_ASSIGNED', message: 'You were assigned "Design holiday campaign banners".',
    relatedTaskId: 'task-3', isRead: true, createdAt: dayAt(-2, 9) }
];

const db = { employees, tasks, comments, approvals, announcements, notifications };
fs.writeFileSync(DB_PATH, JSON.stringify(db, null, 2));

console.log('db.json created.');
console.log('Demo logins:');
console.log('  Manager : maya.chen@workflow360.demo      / Manager@123');
console.log('  Employee: daniel.okafor@workflow360.demo  / Employee@123');
console.log('  Employee: priya.nair@workflow360.demo     / Employee@123');
console.log('  Employee: lucas.moreau@workflow360.demo   / Employee@123');