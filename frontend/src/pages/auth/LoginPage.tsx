import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { toast } from 'sonner'
import { Loader2 } from 'lucide-react'
import { FormField } from '@/components/form/FormField'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { useLoginMutation } from '@/features/auth/authApi'
import { homePathFor } from '@/features/auth/authSlice'
import { errorMessage } from '@/lib/errors'
import { safeRedirect } from '@/lib/forms'
import { AuthCard } from './AuthCard'

const schema = z.object({
  email: z.email('Enter a valid email'),
  password: z.string().min(1, 'Enter your password'),
})
type LoginForm = z.infer<typeof schema>

export function LoginPage() {
  const [login, { isLoading, error }] = useLoginMutation()
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const { register, handleSubmit, formState: { errors } } = useForm<LoginForm>({ resolver: zodResolver(schema) })

  const onSubmit = async (values: LoginForm) => {
    try {
      const { user } = await login({ email: values.email.trim(), password: values.password }).unwrap()
      toast.success(`Welcome back, ${user.fullName}`)
      navigate(safeRedirect(params.get('from')) ?? homePathFor(user.role), { replace: true })
    } catch {
      // shown below the form from the mutation's error
    }
  }

  return (
    <AuthCard
      title="Log in"
      description="Welcome back to HireStream."
      footer={<>No account yet? <Link to="/signup" className="font-medium text-foreground underline">Sign up</Link></>}
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        <FormField id="email" label="Email" error={errors.email?.message}>
          <Input id="email" type="email" autoComplete="email" aria-invalid={!!errors.email} {...register('email')} />
        </FormField>
        <FormField id="password" label="Password" error={errors.password?.message}>
          <Input id="password" type="password" autoComplete="current-password" aria-invalid={!!errors.password}
                 {...register('password')} />
        </FormField>
        {error && <p role="alert" className="text-sm text-destructive">{errorMessage(error)}</p>}
        <Button type="submit" className="w-full" disabled={isLoading}>
          {isLoading && <Loader2 className="animate-spin" />}
          Log in
        </Button>
      </form>
    </AuthCard>
  )
}
