import { z } from 'zod';

const emailSchema = z
  .string()
  .trim()
  .min(1, 'Email is required')
  .email('Enter a valid email address')
  .max(255, 'Email is too long');

export const loginSchema = z.object({
  email: emailSchema,

  password: z
    .string()
    .min(1, 'Password is required')
    .max(64, 'Password cannot exceed 64 characters'),
});

export const registerSchema = z
  .object({
    fullName: z
      .string()
      .trim()
      .min(2, 'Name must contain at least 2 characters')
      .max(100, 'Name cannot exceed 100 characters'),

    email: emailSchema,

    password: z
      .string()
      .min(8, 'Password must contain at least 8 characters')
      .max(64, 'Password cannot exceed 64 characters')
      .refine(
        (value) => new TextEncoder().encode(value).length <= 72,
        'Password cannot exceed 72 UTF-8 bytes'
      ),

    confirmPassword: z
      .string()
      .min(1, 'Please confirm your password'),
  })
  .refine(
    (data) => data.password === data.confirmPassword,
    {
      message: 'Passwords do not match',
      path: ['confirmPassword'],
    }
  );