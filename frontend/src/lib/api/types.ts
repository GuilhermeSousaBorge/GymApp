import type { components } from "./schema";

type Schemas = components["schemas"];

// Os tipos vêm do schema.d.ts (pnpm api:types). O Required existe porque o
// springdoc marca os campos de RESPOSTA como opcionais, mas o backend sempre
// os envia. Os que podem mesmo vir nulos estão listados à parte.
export type Student = Required<
  Omit<Schemas["StudentResponse"], "instructorId" | "birthDate" | "phone" | "healthNotes">
> & {
  instructorId?: string | null;
  birthDate?: string | null;
  phone?: string | null;
  healthNotes?: string | null;
};

export type StudentSummary = Required<Omit<Schemas["StudentSummaryResponse"], "instructorId">> & {
  instructorId?: string | null;
};

export type User = Required<Schemas["UserResponse"]>;

export type CreateStudentInput = Schemas["CreateStudentRequest"];
export type UpdateStudentInput = Schemas["UpdateStudentRequest"];
export type CreateInstructorInput = Schemas["CreateInstructorRequest"];


export type Plan = Required<Schemas["PlanResponse"]>
export type PlanInput = Schemas["PlanRequest"]

export type Exercise = Required<Omit<Schemas["ExerciseResponse"], "equipment" | "instructions" | "videoUrl">> & {
  equipment?: string | null;
  instructions?: string | null;
  videoUrl?: string | null;
};
export type ExerciseInput = Schemas["ExerciseRequest"];
export type MuscleGroup = Exercise["muscleGroup"];

export type Membership = Required<Omit<Schemas["MembershipResponse"], "endsOn">> & { endsOn?: string | null };
export type CreateMembershipInput = Schemas["CreateMembershipRequest"];

export type ChargeSummary = Required<Omit<Schemas["ChargeSummaryResponse"], "paidOn" | "method">> & {
  paidOn?: string | null;
  method?: PaymentMethod | null;
};
/** Uma mensalidade como o próprio aluno vê. */
export type MyCharge = Omit<ChargeSummary, "studentId" | "studentName">;
export type ChargeStatus = NonNullable<Schemas["ChargeSummaryResponse"]["status"]>;
export type PayChargeInput = Schemas["PayChargeRequest"];
export type PaymentMethod = PayChargeInput["method"];
export type BillingSummary = Required<Schemas["BillingSummaryResponse"]>;

export type UserStatus = User["status"]



// Genérico escrito à mão: o OpenAPI gera um tipo por lista, sem generics.
export type PageResponse<T> = {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};
