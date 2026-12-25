"use client";

import type { PageResponse } from "@/lib/api/types";
import { useQuery } from "@tanstack/react-query";
import { cn } from "cn";
import Link from "next/link";

import Message from "@/components/ui/message";

type Props = {
  label: string;
  href: string;
  queryKey: string;
  fetchPage: (params: { page: number; q: string; size: number }) => Promise<PageResponse<unknown>>;
  className?: string;
};

export function StatCard({ label, href, queryKey, fetchPage, className }: Props) {
  const query = useQuery({
    queryKey: [queryKey, "total"],
    queryFn: () => fetchPage({ page: 0, q: "", size: 1 }),
  });

  return (
    <div className={cn("flex flex-col gap-1 rounded-lg bg-muted px-7 py-6", className)}>
      <span className="font-heading text-[5.5rem] leading-[0.95] font-bold">
        {query.data?.totalElements ?? "–"}
      </span>
      <Link href={href} className="self-start font-medium underline underline-offset-4">
        {label}
      </Link>
      {query.isError && (
        <Message role="alert" variant="error">
          {query.error.message}
        </Message>
      )}
    </div>
  );
}