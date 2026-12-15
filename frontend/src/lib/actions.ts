import { toast } from 'sonner'
import { errorMessage } from '@/lib/errors'

/** Runs an admin action and reports the result as a toast. */
export async function runAction(action: () => Promise<unknown>, done: string) {
  try {
    await action()
    toast.success(done)
  } catch (e) {
    toast.error(errorMessage(e as Parameters<typeof errorMessage>[0]))
  }
}
