"use client";
import React, { useEffect } from "react";
import { useRouter } from "next/navigation";
import { isLoggedIn } from "@/lib/auth";
import Navbar from "@/components/Navbar";
import TestForm from "@/app/TestFormClient";

export default function Dashboard() {
  const router = useRouter();

  useEffect(() => {
    if (!isLoggedIn()) router.push("/login");
  }, []);

  return (
    <div>
      <Navbar />
      <TestForm />
    </div>
  );
}
