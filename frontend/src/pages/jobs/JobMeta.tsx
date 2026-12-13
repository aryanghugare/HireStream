import { Briefcase, Clock, IndianRupee, MapPin } from 'lucide-react'
import { formatPlace, formatSalary } from '@/lib/format'
import { EXPERIENCE_LABELS, JOB_TYPE_LABELS, WORK_MODE_LABELS, type Job } from '@/types/job'

/** Place, work mode, type, level and salary of a job, as one row of small facts. */
export function JobMeta({ job }: { job: Job }) {
  const place = formatPlace(job.city, job.country)
  const salary = formatSalary(job.minSalary, job.maxSalary, job.currency)
  const facts = [
    { icon: MapPin, text: [place, job.workMode && WORK_MODE_LABELS[job.workMode]].filter(Boolean).join(' · ') },
    { icon: Briefcase, text: job.jobType ? JOB_TYPE_LABELS[job.jobType] : '' },
    { icon: Clock, text: job.experienceLevel ? EXPERIENCE_LABELS[job.experienceLevel] : '' },
    { icon: IndianRupee, text: salary },
  ].filter((f) => f.text)

  return (
    <ul className="flex flex-wrap gap-x-4 gap-y-1 text-sm text-muted-foreground">
      {facts.map(({ icon: Icon, text }) => (
        <li key={text} className="flex items-center gap-1.5">
          <Icon className="size-4" /> {text}
        </li>
      ))}
    </ul>
  )
}
