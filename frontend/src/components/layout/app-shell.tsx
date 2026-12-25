"use client";

import { useMe } from "@/features/auth/hooks";
import { useRouter } from "next/navigation";
import { useEffect, useState, type ReactNode } from "react";
import SidebarContent from "./sidebar-content";
import { Sheet, SheetContent, SheetTitle, SheetTrigger } from "../ui/sheet";
import { Button } from "../ui/button";

export function AppShell({ children }: { children: ReactNode }){

    const me = useMe();
    const router = useRouter();
    const [menuOpen, setMenuOpen] = useState(false);

    useEffect(() => {
        if(me.isError) router.replace("/login");
    }, [me.isError, router]);

    if(me.isPending) return <div className="flex min-h-screen items-center justify-center text-muted-foreground">Carregando...</div>;

    if(me.isError) return null;

    return(
        <div className="flex min-h-screen flex-col md:flex-row">
            <aside className="sticky top-0 hidden h-screen w-56 shrink-0 bg-muted md:block">
                <SidebarContent me={me.data} />
            </aside>

            <header className="flex items-center justify-between bg-muted px-4 py-2.5 md:hidden">
                <span className="font-heading text-3xl font-bold">GYMAPP</span>
                <Sheet open={menuOpen} onOpenChange={setMenuOpen}>
                <SheetTrigger render={<Button variant="outline" />}>Menu</SheetTrigger>
                <SheetContent side="left">
                    <SheetTitle className="sr-only">Menu</SheetTitle>
                    <SidebarContent me={me.data} onNavigate={() => setMenuOpen(false)} />
                </SheetContent>
                </Sheet>
            </header>

            <main className="min-w-0 flex-1 px-4 py-6 md:px-12 md:py-10">
                <div className="max-w-260">{children}</div>
            </main>
        </div>
    )

}