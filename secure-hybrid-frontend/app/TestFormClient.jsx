"use client";

import dynamic from "next/dynamic";

// ✅ Dynamic import only allowed in client components
const TestForm = dynamic(() => import("../components/TestForm"), {
  ssr: false,
});

export default function TestFormClient() {
  return <TestForm />;
}
