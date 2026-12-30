"use client";

import { ApiError } from "@/lib/api/errors";
import { getMyMembership } from "../api";
import { useQuery } from "@tanstack/react-query";
import Message from "@/components/ui/message";
import { MembershipInfo } from "./membership-info";


async function findMyMembership(){
  try{
    return await getMyMembership()
  }catch(error){
    if(error instanceof ApiError && error.code === "MEMBERSHIP_NOT_FOUND") return null
    throw error
  }
}

export function MyMembership() {

  const myMembership = useQuery({
    queryKey: ["my-membership"],
    queryFn: () => findMyMembership()
  })


  if(myMembership.isPending) return <p>Carregando...</p>
  if(myMembership.isError) return <Message variant="error" role="alert">{myMembership.error.message}</Message>
  if(myMembership.data == null) return <Message variant="empty">Você não tem matrícula ativa. Fale com a recepção.</Message>
  
  return (<MembershipInfo membership={myMembership.data}/>);
}
