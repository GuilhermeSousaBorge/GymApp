import { api } from "@/lib/api/client";
import { queryString } from "@/lib/api/query-string";
import type { PageResponse, User } from "@/lib/api/types";

export const listUsers = ({ page }: { page: number }) =>
  api<PageResponse<User>>(`/api/users${queryString({ page })}`);
