import { useForm, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Link, useNavigate } from 'react-router-dom'
import { toast } from 'sonner'
import { Building2, Loader2, UserRound } from 'lucide-react'
import { FormField } from '@/components/form/FormField'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { useSignupMutation } from '@/features/auth/authApi'
import { homePathFor } from '@/features/auth/authSlice'
import { errorMessage } from '@/lib/errors'
import { applyServerFieldErrors } from '@/lib/forms'
import { cn } from '@/lib/utils'
import { AuthCard } from './AuthCard'

// Same limits as the backend's SignupRequest, so most mistakes are caught before sending.
const schema = z
  .object({
    role: z.enum(['ROLE_JOB_SEEKER', 'ROLE_EMPLOYER']),
    fullName: z.string().trim().min(1, 'Enter your name').max(100, 'At most 100 characters'),
    email: z.email('Enter a valid email'),
    phone: z.string().trim().max(20, 'At most 20 characters'),
    password: z.string().min(8, 'At least 8 characters').max(72, 'At most 72 characters'),
    confirmPassword: z.string(),
  })
  .refine((v) => v.password === v.confirmPassword, { path: ['confirmPassword'], message: 'Passwords do not match' })
type SignupForm = z.infer<typeof schema>

const ROLES = [
  { value: 'ROLE_JOB_SEEKER', label: 'I want a job', text: 'Search and apply for jobs', icon: UserRound },
  { value: 'ROLE_EMPLOYER', label: 'I am hiring', text: 'Post jobs and review applicants', icon: Building2 },
] as const

export function SignupPage() {
  const [signup, { isLoading, error }] = useSignupMutation()
  const navigate = useNavigate()
  const { register, handleSubmit, control, setValue, setError, formState: { errors } } = useForm<SignupForm>({
    resolver: zodResolver(schema),
    defaultValues: { role: 'ROLE_JOB_SEEKER', fullName: '', email: '', phone: '', password: '', confirmPassword: '' },
  })
  const role = useWatch({ control, name: 'role' })

  const onSubmit = async ({ role, fullName, email, phone, password }: SignupForm) => {
    try {
      const { user } = await signup({ role, fullName, email: email.trim(), phone: phone || undefined, password }).unwrap()
      toast.success(`Welcome to HireStream, ${user.fullName}`)
      navigate(homePathFor(user.role), { replace: true })
    } catch (e) {
      applyServerFieldErrors(e as Parameters<typeof applyServerFieldErrors>[0], setError,
        ['fullName', 'email', 'phone', 'password'])
    }
  }

  return (
    <AuthCard
      title="Create your account"
      description="Free for candidates and employers."
      footer={<>Already have an account? <Link to="/login" className="font-medium text-foreground underline">Log in</Link></>}
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        <div role="radiogroup" aria-label="Account type" className="grid grid-cols-2 gap-3">
          {ROLES.map(({ value, label, text, icon: Icon }) => (
            <button
              key={value}
              type="button"
              role="radio"
              aria-checked={role === value}
              onClick={() => setValue('role', value)}
              className={cn(
                'rounded-lg border p-3 text-left transition-colors hover:bg-muted',
                role === value && 'border-primary bg-muted ring-1 ring-primary',
              )}
            >
              <Icon className="mb-2 size-5" />
              <div className="text-sm font-medium">{label}</div>
              <div className="text-xs text-muted-foreground">{text}</div>
            </button>
          ))}
        </div>

        <FormField id="fullName" label={role === 'ROLE_EMPLOYER' ? 'Your name' : 'Full name'} error={errors.fullName?.message}>
          <Input id="fullName" autoComplete="name" aria-invalid={!!errors.fullName} {...register('fullName')} />
        </FormField>
        <FormField id="email" label="Email" error={errors.email?.message}>
          <Input id="email" type="email" autoComplete="email" aria-invalid={!!errors.email} {...register('email')} />
        </FormField>
        <FormField id="phone" label="Phone (optional)" error={errors.phone?.message}>
          <Input id="phone" type="tel" autoComplete="tel" aria-invalid={!!errors.phone} {...register('phone')} />
        </FormField>
        <FormField id="password" label="Password" error={errors.password?.message} hint="8 to 72 characters">
          <Input id="password" type="password" autoComplete="new-password" aria-invalid={!!errors.password}
                 {...register('password')} />
        </FormField>
        <FormField id="confirmPassword" label="Confirm password" error={errors.confirmPassword?.message}>
          <Input id="confirmPassword" type="password" autoComplete="new-password" aria-invalid={!!errors.confirmPassword}
                 {...register('confirmPassword')} />
        </FormField>

        {error && <p role="alert" className="text-sm text-destructive">{errorMessage(error)}</p>}
        <Button type="submit" className="w-full" disabled={isLoading}>
          {isLoading && <Loader2 className="animate-spin" />}
          Create account
        </Button>
      </form>
    </AuthCard>
  )
}
