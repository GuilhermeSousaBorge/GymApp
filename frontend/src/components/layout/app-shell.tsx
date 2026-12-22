"use client";

import { useLogout, useMe } from "@/features/auth/hooks";
import { menuFor } from "@/features/auth/menu";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, type ReactNode } from "react";

export function AppShell({ children }: { children: ReactNode }){

    const me = useMe();
    const logout = useLogout();
    const router = useRouter();

    useEffect(() => {
        if(me.isError) router.replace("/login");
    }, [me.isError, router]);

    if(me.isPending) return <div>Carregando...</div>;

    if(me.isError) return null;

    return(
        <div>
            <header>
                <nav>
                {
                    menuFor(me.data.role).map((item) => (
                        <Link key={item.href} href={item.href}>{item.label}</Link>
                    ))
                }
                </nav>
                <span>{me.data.name}</span>
                <button type="button" onClick={() => {
                    logout.mutate();
                }}>
                    Sair
                </button>
            </header>
            <main>{children}</main>
        </div>
    )

}