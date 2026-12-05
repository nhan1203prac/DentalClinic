import dayjs from 'dayjs'

// Chuyển đổi giữa bước của API và giá trị các ô trong StepFields
export const toStepForm = (step) => ({
  content: step.content,
  serviceId: step.serviceId ?? undefined,
  plannedDate: step.plannedDate ? dayjs(step.plannedDate) : null,
})

export const toStepPayload = (values) => ({
  content: values.content.trim(),
  serviceId: values.serviceId ?? null,
  plannedDate: values.plannedDate ? values.plannedDate.format('YYYY-MM-DD') : null,
})
