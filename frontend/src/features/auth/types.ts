export type Role = "ADMIN" | "STUDENT" | "INSTRUCTOR";

export type Me = {
    id: string;
    name: string;
    email: string;
    role: Role;
}