import { useState } from 'react'
import { toast } from 'sonner'
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogTrigger,
} from '@/components/ui/alert-dialog'
import { Button } from '@/components/ui/button'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'
import { useWithdrawMutation } from '@/features/applications/applicationsApi'
import { errorMessage } from '@/lib/errors'
import type { Application } from '@/types/application'

/** Withdrawing is final: the backend allows one application per job, so the dialog says so. */
export function WithdrawButton({ application }: { application: Application }) {
  const [withdraw, { isLoading }] = useWithdrawMutation()
  const [reason, setReason] = useState('')

  const confirm = async () => {
    try {
      await withdraw({ id: application.id, reason: reason.trim() || undefined }).unwrap()
      toast.success('Application withdrawn')
    } catch (e) {
      toast.error(errorMessage(e as Parameters<typeof errorMessage>[0]))
    }
  }

  return (
    <AlertDialog>
      <AlertDialogTrigger asChild>
        <Button variant="outline" size="sm">Withdraw</Button>
      </AlertDialogTrigger>
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>Withdraw your application?</AlertDialogTitle>
          <AlertDialogDescription>
            Your application to {application.jobTitle} will be withdrawn. You cannot apply to this job again.
          </AlertDialogDescription>
        </AlertDialogHeader>
        <div className="space-y-1.5">
          <Label htmlFor={`reason-${application.id}`}>Reason (optional)</Label>
          <Textarea id={`reason-${application.id}`} rows={3} maxLength={500} value={reason}
                    onChange={(e) => setReason(e.target.value)} />
        </div>
        <AlertDialogFooter>
          <AlertDialogCancel>Keep it</AlertDialogCancel>
          <AlertDialogAction onClick={confirm} disabled={isLoading}>Withdraw</AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
