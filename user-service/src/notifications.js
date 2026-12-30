/**
 * Which event of RabbitMQ gives which notification, and to whom. No database and no network here.
 * `to` = the id of one user, `role` = everybody who has this role. A confidential event
 * (request for help) has no detail: only "something is waiting for you".
 */
const FOR_THE_CANDIDATE = {
  'application.under-review': ['Your application is under review', 'The recruiter is reading it'],
  'application.shortlisted': ['You are on the shortlist', 'Your application is one of the best ones'],
  'application.interviewing': ['You have an interview', 'See the date and the place of your interview'],
  'application.accepted': ['Your application was accepted', 'Congratulations! An agent will follow your first days'],
  'application.rejected': ['Your application was not accepted', 'You can apply to other job offers'],
};

/** The queue of user-service receives these events. */
export const KEYS = [
  'application.submitted',
  'application.withdrawn',
  ...Object.keys(FOR_THE_CANDIDATE),
  'certificate.issued',
  'job.offer.submitted',
  'training.submitted',
  'complaint-request.submitted',
  'complaint.opened',
  'user.deleted',
];

export function notificationsOf(key, event) {
  if (FOR_THE_CANDIDATE[key]) {
    const [title, text] = FOR_THE_CANDIDATE[key];
    const offer = [event.jobTitle, event.companyName].filter(Boolean).join(', ');
    const mine = {
      to: event.candidateId,
      icon: key === 'application.interviewing' ? 'event' : 'assignment_ind',
      title,
      text: offer || text,
      link: `/applications/${event.applicationId}`,
    };
    return key === 'application.accepted' ? [mine, hireToConfirm(event)] : [mine];
  }
  const candidate = event.candidateName ?? 'A candidate';
  const offer = event.jobTitle ?? 'your job offer';
  switch (key) {
    case 'application.submitted':
      return [
        {
          to: event.recruiterId,
          icon: 'assignment_ind',
          title: 'New application',
          text: `${candidate} applied to ${offer}`,
          link: `/applications/${event.applicationId}`,
        },
      ];
    case 'application.withdrawn':
      return [
        {
          to: event.recruiterId,
          icon: 'undo',
          title: 'Application withdrawn',
          text: `${candidate} no longer applies to ${offer}`,
          link: `/applications/${event.applicationId}`,
        },
      ];
    case 'certificate.issued':
      return [
        {
          to: event.candidateId,
          icon: 'workspace_premium',
          title: 'Your certificate is ready',
          text: event.trainingTitle ?? 'You can download it',
          link: '/trainings/my-enrollments',
        },
      ];
    case 'job.offer.submitted':
      return [
        {
          role: 'ADMIN',
          icon: 'work',
          title: 'New job offer to review',
          text: [event.jobTitle, event.companyName].filter(Boolean).join(', '),
          link: '/jobs/review',
        },
      ];
    case 'training.submitted':
      return [
        {
          role: 'ADMIN',
          icon: 'school',
          title: 'New training to approve',
          text: event.trainingTitle ?? 'A trainer is waiting for you',
          link: '/trainings/admin',
        },
      ];
    case 'complaint-request.submitted':
      return [
        {
          role: 'AGENT_MEDIATION',
          icon: 'support_agent',
          title: 'New request for help',
          text: 'A candidate needs a mediation agent',
          link: '/reputation/complaint-requests',
        },
      ];
    case 'complaint.opened':
      return [
        {
          to: event.requesterKeycloakId,
          icon: 'support_agent',
          title: 'Your request for help was accepted',
          text: 'An agent opened an official complaint',
          link: '/reputation/my-complaint-requests',
        },
      ];
    default:
      return [];
  }
}

function hireToConfirm({ candidateName, companyName }) {
  return {
    role: 'AGENT_MEDIATION',
    icon: 'work_history',
    title: 'New hire to confirm',
    text: [candidateName ?? 'A candidate', companyName].filter(Boolean).join(', '),
    link: '/reputation/follow-ups',
  };
}

/** Saves the notifications of an event, and gives them to their user. */
export class NotificationsService {
  constructor(repository, users) {
    this.repository = repository;
    this.users = users;
  }

  async handle(key, event) {
    if (key === 'user.deleted') return this.repository.deleteOf(event.userId);
    for (const { to, role, ...notification } of notificationsOf(key, event)) {
      const users = role ? await this.activeUsers(role) : [to].filter(Boolean);
      for (const userId of users) {
        // The same event can arrive twice: with the same id, it is saved only once
        await this.repository.save({ id: `${event.eventId}:${userId}`, userId, ...notification });
      }
    }
  }

  async activeUsers(role) {
    return (await this.users.list({ role })).filter((user) => user.enabled).map((user) => user.id);
  }

  async mine(user) {
    const [unread, items] = await Promise.all([
      this.repository.countUnread(user.id),
      this.repository.latest(user.id),
    ]);
    return { unread, items };
  }

  markAllRead(user) {
    return this.repository.markAllRead(user.id);
  }
}
