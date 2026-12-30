import { after, before, describe, it } from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  writeBatch,
} from "firebase/firestore";

const PROJECT_ID = "demo-no-project";
const DATABASE_ID = "ai-studio-android-messbond-413d1153-18d7-49a7-8e71-afb1bdcd0c0b";

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: fs.readFileSync("firestore.rules", "utf8"),
      host: "127.0.0.1",
      port: 8085,
    },
  });
});

after(async () => {
  await testEnv?.cleanup();
});

describe("AmarMess Private Mess Isolation Rules", () => {
  it("allows user A to create Mess A, blocks listing messes, and isolates Mess A from user B", async () => {
    const dbA = testEnv.authenticatedContext("userA").firestore(DATABASE_ID);
    const dbB = testEnv.authenticatedContext("userB").firestore(DATABASE_ID);

    // Create user profiles
    await assertSucceeds(
      setDoc(doc(dbA, "users", "userA"), {
        name: "User A",
        phone: "01711111111",
        email: "a@example.com",
        photoUrl: "https://example.com/a.jpg",
        photoData: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
        activeMessId: "",
        createdAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      setDoc(doc(dbB, "users", "userB"), {
        name: "User B",
        phone: "01722222222",
        email: "b@example.com",
        photoUrl: "",
        photoData: "",
        activeMessId: "",
        createdAt: serverTimestamp(),
      })
    );

    // Atomic Create Mess by user A
    const batch = writeBatch(dbA);
    batch.set(doc(dbA, "messes", "messA"), {
      name: "Green Mess",
      area: "Dhanmondi",
      createdBy: "userA",
      createdAt: serverTimestamp(),
      inviteCode: "MES-ABC123",
      inviteCodeActive: true,
    });
    batch.set(doc(dbA, "invite_codes", "MES-ABC123"), {
      messId: "messA",
      active: true,
    });
    batch.set(doc(dbA, "mess_members", "messA_userA"), {
      messId: "messA",
      userId: "userA",
      userName: "User A",
      userPhone: "01711111111",
      userPhotoUrl: "https://example.com/a.jpg",
      role: "manager",
      status: "active",
      joinedAt: serverTimestamp(),
    });
    batch.set(doc(dbA, "mess_settings", "messA"), {
      minimumMeal: 30,
    });
    batch.update(doc(dbA, "users", "userA"), {
      activeMessId: "messA",
    });
    await assertSucceeds(batch.commit());

    // Nobody can list messes or invite_codes or users
    await assertFails(getDocs(collection(dbB, "messes")));
    await assertFails(getDocs(collection(dbB, "invite_codes")));
    await assertFails(getDocs(collection(dbB, "users")));

    // Non-member userB cannot read messA, its members, settings, or userA's users doc
    await assertFails(getDoc(doc(dbB, "messes", "messA")));
    await assertFails(getDoc(doc(dbB, "mess_members", "messA_userA")));
    await assertFails(getDoc(doc(dbB, "mess_settings", "messA")));
    await assertFails(getDoc(doc(dbB, "users", "userA")));
  });

  it("allows non-member userB to lookup exact invite code, request join, and manager userA to approve", async () => {
    const dbA = testEnv.authenticatedContext("userA").firestore(DATABASE_ID);
    const dbB = testEnv.authenticatedContext("userB").firestore(DATABASE_ID);

    // User B looks up exact code
    const codeSnap = await assertSucceeds(getDoc(doc(dbB, "invite_codes", "MES-ABC123")));
    assert.equal(codeSnap.exists(), true);
    assert.equal(codeSnap.data().messId, "messA");

    // User B creates pending join request
    await assertSucceeds(
      setDoc(doc(dbB, "join_requests", "messA_userB"), {
        messId: "messA",
        userId: "userB",
        userName: "User B",
        userPhone: "01722222222",
        userPhotoUrl: "",
        status: "pending",
        createdAt: serverTimestamp(),
        decidedBy: "",
        decidedAt: null,
      })
    );

    // User B can read own join request
    await assertSucceeds(
      getDocs(query(collection(dbB, "join_requests"), where("userId", "==", "userB")))
    );

    // Non-manager userB cannot approve own request
    await assertFails(
      updateDoc(doc(dbB, "join_requests", "messA_userB"), {
        status: "approved",
        decidedBy: "userB",
        decidedAt: serverTimestamp(),
      })
    );

    // Manager userA approves atomically
    const approveBatch = writeBatch(dbA);
    approveBatch.update(doc(dbA, "join_requests", "messA_userB"), {
      status: "approved",
      decidedBy: "userA",
      decidedAt: serverTimestamp(),
    });
    approveBatch.set(doc(dbA, "mess_members", "messA_userB"), {
      messId: "messA",
      userId: "userB",
      userName: "User B",
      userPhone: "01722222222",
      userPhotoUrl: "",
      role: "member",
      status: "active",
      joinedAt: serverTimestamp(),
    });
    approveBatch.update(doc(dbA, "users", "userB"), {
      activeMessId: "messA",
    });
    await assertSucceeds(approveBatch.commit());

    // Now userB can read messA and co-member userA's photoData, and update own profile (name, phone, photoUrl, photoData)
    await assertSucceeds(getDoc(doc(dbB, "messes", "messA")));
    await assertSucceeds(getDoc(doc(dbB, "users", "userA")));
    await assertSucceeds(
      updateDoc(doc(dbB, "users", "userB"), {
        name: "User B Updated",
        phone: "01733333333",
        photoUrl: "https://example.com/b_new.jpg",
        photoData: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      })
    );
    await assertFails(
      updateDoc(doc(dbB, "users", "userB"), {
        email: "newemail@example.com",
      })
    );
    await assertFails(
      updateDoc(doc(dbB, "users", "userA"), {
        name: "Tampered",
      })
    );
    await assertFails(
      updateDoc(doc(dbB, "users", "userB"), {
        photoData: "not-a-valid-data-uri",
      })
    );
    await assertFails(
      updateDoc(doc(dbB, "mess_members", "messA_userB"), {
        userPhotoUrl: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      })
    );
  });

  it("blocks manager leave, allows atomic manager transfer, and allows member leave", async () => {
    const dbA = testEnv.authenticatedContext("userA").firestore(DATABASE_ID);
    const dbB = testEnv.authenticatedContext("userB").firestore(DATABASE_ID);

    // Manager userA cannot leave without transferring
    await assertFails(
      updateDoc(doc(dbA, "mess_members", "messA_userA"), {
        status: "left",
      })
    );

    // Atomic manager transfer from userA to userB
    const transferBatch = writeBatch(dbA);
    transferBatch.set(doc(dbA, "manager_transfers", "t1"), {
      messId: "messA",
      fromUserId: "userA",
      toUserId: "userB",
      status: "completed",
      createdAt: serverTimestamp(),
      completedAt: serverTimestamp(),
    });
    transferBatch.update(doc(dbA, "mess_members", "messA_userB"), {
      role: "manager",
    });
    transferBatch.update(doc(dbA, "mess_members", "messA_userA"), {
      role: "member",
    });
    await assertSucceeds(transferBatch.commit());

    // Now userA (who is a member) can leave
    const leaveBatch = writeBatch(dbA);
    leaveBatch.update(doc(dbA, "mess_members", "messA_userA"), {
      status: "left",
    });
    leaveBatch.update(doc(dbA, "users", "userA"), {
      activeMessId: "",
    });
    await assertSucceeds(leaveBatch.commit());

    // Left userA can no longer read messA or userB's users doc, and userB can no longer read userA's users doc
    await assertFails(getDoc(doc(dbA, "messes", "messA")));
    await assertFails(getDoc(doc(dbA, "users", "userB")));
    await assertFails(getDoc(doc(dbB, "users", "userA")));

    // Cross-mess outsider userC in messB cannot read messA members' users docs
    const dbC = testEnv.authenticatedContext("userC").firestore(DATABASE_ID);
    await assertSucceeds(
      setDoc(doc(dbC, "users", "userC"), {
        name: "User C",
        phone: "01733333333",
        email: "c@example.com",
        photoUrl: "",
        activeMessId: "",
        createdAt: serverTimestamp(),
      })
    );
    const batchC = writeBatch(dbC);
    batchC.set(doc(dbC, "messes", "messB"), {
      name: "Blue Mess",
      area: "Uttara",
      createdBy: "userC",
      createdAt: serverTimestamp(),
      inviteCode: "MES-BBB222",
      inviteCodeActive: true,
    });
    batchC.set(doc(dbC, "invite_codes", "MES-BBB222"), { messId: "messB", active: true });
    batchC.set(doc(dbC, "mess_members", "messB_userC"), {
      messId: "messB",
      userId: "userC",
      userName: "User C",
      userPhone: "01733333333",
      userPhotoUrl: "",
      role: "manager",
      status: "active",
      joinedAt: serverTimestamp(),
    });
    batchC.set(doc(dbC, "mess_settings", "messB"), { minimumMeal: 30 });
    batchC.update(doc(dbC, "users", "userC"), { activeMessId: "messB" });
    await assertSucceeds(batchC.commit());
    await assertFails(getDoc(doc(dbC, "users", "userB")));
    await assertFails(getDoc(doc(dbB, "users", "userC")));

    // New manager userB can regenerate invite code
    const regenBatch = writeBatch(dbB);
    regenBatch.update(doc(dbB, "invite_codes", "MES-ABC123"), { active: false });
    regenBatch.set(doc(dbB, "invite_codes", "MES-XYZ789"), { messId: "messA", active: true });
    regenBatch.update(doc(dbB, "messes", "messA"), {
      inviteCode: "MES-XYZ789",
      inviteCodeActive: true,
    });
    await assertSucceeds(regenBatch.commit());
  });

  it("enforces manager-only creation, active-member read, and immutability on deposits", async () => {
    const dbB = testEnv.authenticatedContext("userB").firestore(DATABASE_ID); // manager of messA
    const dbC = testEnv.authenticatedContext("userC").firestore(DATABASE_ID); // outsider (messB)
    const dbD = testEnv.authenticatedContext("userD").firestore(DATABASE_ID); // active member of messA

    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const adminDb = ctx.firestore(DATABASE_ID);
      await setDoc(doc(adminDb, "users", "userD"), {
        name: "User D",
        phone: "01744444444",
        email: "d@example.com",
        photoUrl: "",
        activeMessId: "messA",
        createdAt: serverTimestamp(),
      });
      await setDoc(doc(adminDb, "mess_members", "messA_userD"), {
        messId: "messA",
        userId: "userD",
        userName: "User D",
        userPhone: "01744444444",
        userPhotoUrl: "",
        role: "member",
        status: "active",
        joinedAt: serverTimestamp(),
      });
    });

    // Ordinary member userD cannot create deposit
    await assertFails(
      setDoc(doc(dbD, "deposits", "dep_unauth"), {
        messId: "messA",
        userId: "userD",
        amount: 1000,
        method: "cash",
        note: "",
        recordedBy: "userD",
        type: "deposit",
        relatedDepositId: "",
        receiptNo: "RCP-071226-1234",
        receiptUrl: "",
        createdAt: serverTimestamp(),
      })
    );

    // Manager userB cannot create deposit with invalid date format
    await assertFails(
      setDoc(doc(dbB, "deposits", "dep_bad_date"), {
        messId: "messA",
        userId: "userD",
        amount: 1500,
        method: "bkash",
        note: "Dec deposit",
        recordedBy: "userB",
        type: "deposit",
        relatedDepositId: "",
        receiptNo: "RCP-071226-4821",
        receiptUrl: "",
        date: "15-12-2026",
        createdAt: serverTimestamp(),
      })
    );

    // Manager userB can create deposit for userD with manual YYYY-MM-DD date
    await assertSucceeds(
      setDoc(doc(dbB, "deposits", "dep_1"), {
        messId: "messA",
        userId: "userD",
        amount: 1500,
        method: "bkash",
        note: "Dec deposit",
        recordedBy: "userB",
        type: "deposit",
        relatedDepositId: "",
        receiptNo: "RCP-071226-4821",
        receiptUrl: "",
        date: "2026-12-06",
        createdAt: serverTimestamp(),
      })
    );

    // Active member userD can read messA deposits; outsider userC cannot
    await assertSucceeds(getDocs(query(collection(dbD, "deposits"), where("messId", "==", "messA"))));
    await assertFails(getDoc(doc(dbC, "deposits", "dep_1")));
    await assertFails(getDocs(query(collection(dbC, "deposits"), where("messId", "==", "messA"))));

    // Financial fields can never be updated
    await assertFails(updateDoc(doc(dbB, "deposits", "dep_1"), { amount: 9999 }));
    await assertFails(updateDoc(doc(dbD, "deposits", "dep_1"), { note: "tamper" }));

    // Manager can backfill empty receiptUrl once, but cannot overwrite non-empty receiptUrl
    await assertSucceeds(
      updateDoc(doc(dbB, "deposits", "dep_1"), {
        receiptUrl: "https://storage.example.com/receipts/messA/dep_1.pdf",
      })
    );
    await assertFails(
      updateDoc(doc(dbB, "deposits", "dep_1"), {
        receiptUrl: "https://storage.example.com/receipts/messA/dep_1_v2.pdf",
      })
    );

    // Manager can create deduction (with manual date) and reversal (without date)
    await assertSucceeds(
      setDoc(doc(dbB, "deposits", "ded_1"), {
        messId: "messA",
        userId: "userD",
        amount: 200,
        method: "",
        note: "Broken glass",
        recordedBy: "userB",
        type: "deduction",
        relatedDepositId: "",
        receiptNo: "",
        receiptUrl: "",
        date: "2026-12-06",
        createdAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      setDoc(doc(dbB, "deposits", "rev_1"), {
        messId: "messA",
        userId: "userD",
        amount: 1500,
        method: "",
        note: "Wrong amount",
        recordedBy: "userB",
        type: "reversal",
        relatedDepositId: "dep_1",
        receiptNo: "",
        receiptUrl: "",
        createdAt: serverTimestamp(),
      })
    );
  });

  it("enforces manager-only creation/update and owner+manager-only read on settlements", async () => {
    const dbB = testEnv.authenticatedContext("userB").firestore(DATABASE_ID); // manager of messA
    const dbC = testEnv.authenticatedContext("userC").firestore(DATABASE_ID); // outsider
    const dbD = testEnv.authenticatedContext("userD").firestore(DATABASE_ID); // member of messA

    // Member cannot create settlement
    await assertFails(
      setDoc(doc(dbD, "settlements", "messA_2026-12_userD"), {
        messId: "messA",
        userId: "userD",
        month: "2026-12",
        totalDeposits: 1500,
        deductionsTotal: 200,
        balanceBefore: 1300,
        billAmount: 1000,
        result: 300,
        totalMeals: "25",
        handoverDate: "2026-12-31",
        status: "pending",
        pdfUrl: "",
        createdBy: "userD",
        createdAt: serverTimestamp(),
      })
    );

    // Manager creates settlement + settlement deposit entry atomically
    const settleBatch = writeBatch(dbB);
    settleBatch.set(doc(dbB, "settlements", "messA_2026-12_userD"), {
      messId: "messA",
      userId: "userD",
      month: "2026-12",
      totalDeposits: 1500,
      deductionsTotal: 200,
      balanceBefore: 1300,
      billAmount: 1000,
      result: 300,
      totalMeals: "25",
      handoverDate: "2026-12-31",
      status: "pending",
      pdfUrl: "",
      createdBy: "userB",
      createdAt: serverTimestamp(),
    });
    settleBatch.set(doc(dbB, "deposits", "settle_dep_userD"), {
      messId: "messA",
      userId: "userD",
      amount: 1000,
      method: "",
      note: "2026-12",
      recordedBy: "userB",
      type: "settlement",
      relatedDepositId: "messA_2026-12_userD",
      receiptNo: "",
      receiptUrl: "",
      createdAt: serverTimestamp(),
    });
    await assertSucceeds(settleBatch.commit());

    // Member D can read own settlement via scoped query, but not all mess settlements unscoped; outsider C fails
    await assertSucceeds(getDoc(doc(dbD, "settlements", "messA_2026-12_userD")));
    await assertSucceeds(
      getDocs(
        query(
          collection(dbD, "settlements"),
          where("messId", "==", "messA"),
          where("userId", "==", "userD")
        )
      )
    );
    await assertFails(getDocs(query(collection(dbD, "settlements"), where("messId", "==", "messA"))));
    await assertFails(getDoc(doc(dbC, "settlements", "messA_2026-12_userD")));

    // Manager can read all mess settlements, update pdfUrl, and mark completed with settlement_clear
    await assertSucceeds(getDocs(query(collection(dbB, "settlements"), where("messId", "==", "messA"))));
    await assertFails(updateDoc(doc(dbD, "settlements", "messA_2026-12_userD"), { status: "completed" }));
    await assertFails(updateDoc(doc(dbD, "settlements", "messA_2026-12_userD"), { lastReminderAt: serverTimestamp() }));
    await assertFails(
      updateDoc(doc(dbB, "settlements", "messA_2026-12_userD"), {
        lastReminderAt: serverTimestamp(),
        billAmount: 999,
      })
    );
    await assertSucceeds(
      updateDoc(doc(dbB, "settlements", "messA_2026-12_userD"), {
        lastReminderAt: serverTimestamp(),
      })
    );
    // Manager can send a reminder again (overwriting lastReminderAt)
    await assertSucceeds(
      updateDoc(doc(dbB, "settlements", "messA_2026-12_userD"), {
        lastReminderAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      updateDoc(doc(dbB, "settlements", "messA_2026-12_userD"), {
        pdfUrl: "https://storage.example.com/statements/messA/messA_2026-12_userD.pdf",
      })
    );
    const clearBatch = writeBatch(dbB);
    clearBatch.set(doc(dbB, "deposits", "clear_userD"), {
      messId: "messA",
      userId: "userD",
      amount: -300,
      method: "",
      note: "2026-12",
      recordedBy: "userB",
      type: "settlement_clear",
      relatedDepositId: "messA_2026-12_userD",
      receiptNo: "",
      receiptUrl: "",
      createdAt: serverTimestamp(),
    });
    clearBatch.update(doc(dbB, "settlements", "messA_2026-12_userD"), {
      status: "completed",
    });
    await assertSucceeds(clearBatch.commit());
  });

  it("enforces manager-only writes on meals and manager-only writes + member reads on bazar_entries", async () => {
    const dbB = testEnv.authenticatedContext("userB").firestore(DATABASE_ID); // manager
    const dbD = testEnv.authenticatedContext("userD").firestore(DATABASE_ID); // active member
    const dbC = testEnv.authenticatedContext("userC").firestore(DATABASE_ID); // outsider

    // Member D cannot write meals; Manager B can create & update meals; outsider C cannot read
    await assertFails(
      setDoc(doc(dbD, "meals", "messA_2026-12-07_userD"), {
        messId: "messA",
        userId: "userD",
        date: "2026-12-07",
        breakfast: 1,
        lunch: 1,
        dinner: 1,
        guest: 0,
        updatedBy: "userD",
        updatedAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      setDoc(doc(dbB, "meals", "messA_2026-12-07_userD"), {
        messId: "messA",
        userId: "userD",
        date: "2026-12-07",
        breakfast: 0.5,
        lunch: 1,
        dinner: 1.5,
        guest: 0.5,
        updatedBy: "userB",
        updatedAt: serverTimestamp(),
      })
    );
    await assertSucceeds(getDocs(query(collection(dbD, "meals"), where("messId", "==", "messA"))));
    await assertFails(getDoc(doc(dbC, "meals", "messA_2026-12-07_userD")));

    // Ordinary member D cannot add bazar (even for themselves); outsider C also fails
    await assertFails(
      setDoc(doc(dbD, "bazar_entries", "baz_member_self"), {
        messId: "messA",
        buyerId: "userD",
        date: "2026-12-07",
        items: "চাল, ডাল",
        amount: 650,
        receiptPhotoUrl: "",
        receiptPhotoData: "",
        note: "",
        createdBy: "userD",
        createdAt: serverTimestamp(),
      })
    );
    await assertFails(
      setDoc(doc(dbD, "bazar_entries", "baz_invalid"), {
        messId: "messA",
        buyerId: "userB",
        date: "2026-12-07",
        items: "Rice",
        amount: 500,
        receiptPhotoUrl: "",
        note: "",
        createdBy: "userD",
        createdAt: serverTimestamp(),
      })
    );
    await assertFails(
      setDoc(doc(dbC, "bazar_entries", "baz_c1"), {
        messId: "messA",
        buyerId: "userC",
        date: "2026-12-07",
        items: "Eggs",
        amount: 100,
        receiptPhotoUrl: "",
        receiptPhotoData: "",
        note: "",
        createdBy: "userC",
        createdAt: serverTimestamp(),
      })
    );

    // Manager B can create bazar entry for active member D (and self), and invalid receiptPhotoData fails
    await assertFails(
      setDoc(doc(dbB, "bazar_entries", "baz_bad_photo"), {
        messId: "messA",
        buyerId: "userD",
        date: "2026-12-07",
        items: "ডিম",
        amount: 200,
        receiptPhotoUrl: "",
        receiptPhotoData: "invalid-base64",
        note: "",
        createdBy: "userB",
        createdAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      setDoc(doc(dbB, "bazar_entries", "baz_d1"), {
        messId: "messA",
        buyerId: "userD",
        date: "2026-12-07",
        items: "চাল, ডাল",
        amount: 650,
        receiptPhotoUrl: "",
        receiptPhotoData: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
        note: "সকালের বাজার",
        createdBy: "userB",
        createdAt: serverTimestamp(),
      })
    );

    // Active member D can read/list bazar_entries; outsider C cannot
    await assertSucceeds(getDoc(doc(dbD, "bazar_entries", "baz_d1")));
    await assertSucceeds(getDocs(query(collection(dbD, "bazar_entries"), where("messId", "==", "messA"))));
    await assertFails(getDoc(doc(dbC, "bazar_entries", "baz_d1")));

    // Member D cannot edit or delete bazar entry; Manager B can edit & delete
    await assertFails(updateDoc(doc(dbD, "bazar_entries", "baz_d1"), { amount: 700 }));
    await assertFails(deleteDoc(doc(dbD, "bazar_entries", "baz_d1")));
    await assertSucceeds(updateDoc(doc(dbB, "bazar_entries", "baz_d1"), { amount: 700, items: "চাল, ডাল, তেল", receiptPhotoData: "" }));
    await assertSucceeds(deleteDoc(doc(dbB, "bazar_entries", "baz_d1")));
  });

  it("enforces manager-only writes and active-member reads on extra_expenses and mess_settings", async () => {
    const dbB = testEnv.authenticatedContext("userB").firestore(DATABASE_ID); // manager
    const dbD = testEnv.authenticatedContext("userD").firestore(DATABASE_ID); // active member
    const dbC = testEnv.authenticatedContext("userC").firestore(DATABASE_ID); // outsider

    // Member D cannot create extra_expenses; outsider C cannot create; Manager B can create equal & custom
    await assertFails(
      setDoc(doc(dbD, "extra_expenses", "exp_invalid"), {
        messId: "messA",
        title: "গ্যাস বিল",
        amount: 1200,
        date: "2026-12-07",
        splitType: "equal",
        splitUserIds: [],
        createdBy: "userD",
        createdAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      setDoc(doc(dbB, "extra_expenses", "exp_1"), {
        messId: "messA",
        title: "গ্যাস বিল",
        amount: 1200,
        date: "2026-12-07",
        splitType: "equal",
        splitUserIds: [],
        createdBy: "userB",
        createdAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      setDoc(doc(dbB, "extra_expenses", "exp_2"), {
        messId: "messA",
        title: "অন্যান্য",
        amount: 500,
        date: "2026-12-07",
        splitType: "custom",
        splitUserIds: ["userD"],
        createdBy: "userB",
        createdAt: serverTimestamp(),
      })
    );

    // Active member D can read; outsider C fails
    await assertSucceeds(getDocs(query(collection(dbD, "extra_expenses"), where("messId", "==", "messA"))));
    await assertFails(getDoc(doc(dbC, "extra_expenses", "exp_1")));

    // Member D cannot edit/delete; Manager B can edit/delete
    await assertFails(updateDoc(doc(dbD, "extra_expenses", "exp_1"), { amount: 1500 }));
    await assertFails(deleteDoc(doc(dbD, "extra_expenses", "exp_1")));
    await assertSucceeds(updateDoc(doc(dbB, "extra_expenses", "exp_1"), { amount: 1500 }));
    await assertSucceeds(deleteDoc(doc(dbB, "extra_expenses", "exp_2")));

    // Only manager can update mess_settings.minimumMeal
    await assertFails(updateDoc(doc(dbD, "mess_settings", "messA"), { minimumMeal: 25 }));
    await assertSucceeds(updateDoc(doc(dbB, "mess_settings", "messA"), { minimumMeal: 25 }));
  });

  it("enforces manager-only single-create, active-member read, and immutable no-update/delete on monthly_reports", async () => {
    const dbB = testEnv.authenticatedContext("userB").firestore(DATABASE_ID); // manager
    const dbD = testEnv.authenticatedContext("userD").firestore(DATABASE_ID); // active member
    const dbC = testEnv.authenticatedContext("userC").firestore(DATABASE_ID); // outsider

    const validReportPayload = {
      messId: "messA",
      month: "2026-12",
      messName: "Green Mess",
      totalBazar: 12000,
      totalMeals: 180.5,
      mealRate: 66.48,
      totalExtraExpenses: 1500,
      handoverDate: "2026-12-31",
      createdBy: "userB",
      createdByName: "User B",
      createdAt: serverTimestamp(),
      members: [
        {
          userId: "userB",
          userName: "User B",
          totalMeals: 90,
          totalDeposits: 6000,
          billAmount: 6733,
          result: -733,
        },
        {
          userId: "userD",
          userName: "User D",
          totalMeals: 90.5,
          totalDeposits: 7500,
          billAmount: 6767,
          result: 733,
        },
      ],
    };

    // Active non-manager member D cannot create monthly report
    await assertFails(
      setDoc(doc(dbD, "monthly_reports", "messA_2026-12"), {
        ...validReportPayload,
        createdBy: "userD",
      })
    );

    // Outsider C cannot create monthly report
    await assertFails(
      setDoc(doc(dbC, "monthly_reports", "messA_2026-12"), {
        ...validReportPayload,
        createdBy: "userC",
      })
    );

    // Manager B cannot create with mismatched document ID
    await assertFails(
      setDoc(doc(dbB, "monthly_reports", "wrong_id"), validReportPayload)
    );

    // Manager B cannot create with ghost/extra field
    await assertFails(
      setDoc(doc(dbB, "monthly_reports", "messA_2026-12"), {
        ...validReportPayload,
        extraField: "hack",
      })
    );

    // Manager B creates the valid monthly report for 2026-12
    await assertSucceeds(
      setDoc(doc(dbB, "monthly_reports", "messA_2026-12"), validReportPayload)
    );

    // Duplicate create for the same mess + month fails (already exists -> update denied)
    await assertFails(
      setDoc(doc(dbB, "monthly_reports", "messA_2026-12"), validReportPayload)
    );

    // Active members B and D can read and list by messId; outsider C cannot
    await assertSucceeds(getDoc(doc(dbD, "monthly_reports", "messA_2026-12")));
    await assertSucceeds(getDocs(query(collection(dbD, "monthly_reports"), where("messId", "==", "messA"))));
    await assertSucceeds(getDocs(query(collection(dbB, "monthly_reports"), where("messId", "==", "messA"))));
    await assertFails(getDoc(doc(dbC, "monthly_reports", "messA_2026-12")));
    await assertFails(getDocs(query(collection(dbC, "monthly_reports"), where("messId", "==", "messA"))));

    // Nobody (not even manager B) can update a monthly report or delete a report within 365 days
    await assertFails(updateDoc(doc(dbB, "monthly_reports", "messA_2026-12"), { totalBazar: 13000 }));
    await assertFails(deleteDoc(doc(dbB, "monthly_reports", "messA_2026-12")));
    await assertFails(deleteDoc(doc(dbD, "monthly_reports", "messA_2026-12")));

    // Seed an older report created 366 days ago (1 year+) to verify 12-month auto-cleanup & next-manager access
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const adminDb = ctx.firestore(DATABASE_ID);
      await setDoc(doc(adminDb, "monthly_reports", "messA_2025-11"), {
        ...validReportPayload,
        month: "2025-11",
        createdAt: new Date(Date.now() - 366 * 24 * 60 * 60 * 1000),
      });
    });

    // Non-manager D and outsider C cannot delete expired report
    await assertFails(deleteDoc(doc(dbD, "monthly_reports", "messA_2025-11")));
    await assertFails(deleteDoc(doc(dbC, "monthly_reports", "messA_2025-11")));

    // Transfer manager role to member D; new manager D can read old 2026-12 report and delete expired 2025-11 report
    const transferBatch = writeBatch(dbB);
    transferBatch.update(doc(dbB, "mess_members", "messA_userB"), { role: "member" });
    transferBatch.update(doc(dbB, "mess_members", "messA_userD"), { role: "manager" });
    await assertSucceeds(transferBatch.commit());

    await assertSucceeds(getDoc(doc(dbD, "monthly_reports", "messA_2026-12")));
    await assertSucceeds(getDocs(query(collection(dbD, "monthly_reports"), where("messId", "==", "messA"))));
    await assertSucceeds(deleteDoc(doc(dbD, "monthly_reports", "messA_2025-11")));
  });

  it("allows manager to atomically kick an active member, blocks self/manager/member kicks and partial updates, and revokes mess access while keeping history", async () => {
    const dbB = testEnv.authenticatedContext("userB").firestore(DATABASE_ID); // manager of messA
    const dbC = testEnv.authenticatedContext("userC").firestore(DATABASE_ID); // manager of messB (outsider to messA)
    const dbD = testEnv.authenticatedContext("userD").firestore(DATABASE_ID); // active member of messA

    // Seed an active member E in messA to test member-on-member kick denial
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const adminDb = ctx.firestore(DATABASE_ID);
      await setDoc(doc(adminDb, "users", "userE"), {
        name: "User E",
        phone: "01755555555",
        email: "e@example.com",
        photoUrl: "",
        activeMessId: "messA",
        createdAt: serverTimestamp(),
      });
      await setDoc(doc(adminDb, "mess_members", "messA_userE"), {
        messId: "messA",
        userId: "userE",
        userName: "User E",
        userPhone: "01755555555",
        userPhotoUrl: "",
        role: "member",
        status: "active",
        joinedAt: serverTimestamp(),
      });
    });

    // 1. Regular member D cannot kick member E (even atomically)
    const memberKickBatch = writeBatch(dbD);
    memberKickBatch.update(doc(dbD, "mess_members", "messA_userE"), { status: "left" });
    memberKickBatch.update(doc(dbD, "users", "userE"), { activeMessId: "" });
    await assertFails(memberKickBatch.commit());

    // 2. Outsider manager C (of messB) cannot kick member D (of messA)
    const outsiderKickBatch = writeBatch(dbC);
    outsiderKickBatch.update(doc(dbC, "mess_members", "messA_userD"), { status: "left" });
    outsiderKickBatch.update(doc(dbC, "users", "userD"), { activeMessId: "" });
    await assertFails(outsiderKickBatch.commit());

    // 3. Manager B cannot kick themselves
    const selfKickBatch = writeBatch(dbB);
    selfKickBatch.update(doc(dbB, "mess_members", "messA_userB"), { status: "left" });
    selfKickBatch.update(doc(dbB, "users", "userB"), { activeMessId: "" });
    await assertFails(selfKickBatch.commit());

    // 4. Manager B cannot kick member D WITHOUT clearing users/userD.activeMessId in the same batch
    await assertFails(
      updateDoc(doc(dbB, "mess_members", "messA_userD"), { status: "left" })
    );

    // 5. Manager B cannot clear users/userD.activeMessId WITHOUT setting mess_members/messA_userD.status = 'left'
    await assertFails(
      updateDoc(doc(dbB, "users", "userD"), { activeMessId: "" })
    );

    // 6. Manager B cannot modify extra fields during kick
    const extraFieldKickBatch = writeBatch(dbB);
    extraFieldKickBatch.update(doc(dbB, "mess_members", "messA_userD"), { status: "left" });
    extraFieldKickBatch.update(doc(dbB, "users", "userD"), { activeMessId: "", name: "Hacked" });
    await assertFails(extraFieldKickBatch.commit());

    // 7. Manager B atomically kicks member D
    const validKickBatch = writeBatch(dbB);
    validKickBatch.update(doc(dbB, "mess_members", "messA_userD"), { status: "left" });
    validKickBatch.update(doc(dbB, "users", "userD"), { activeMessId: "" });
    await assertSucceeds(validKickBatch.commit());

    // 8. Kicked member D immediately loses read/write access to messA collections and co-members
    await assertFails(getDoc(doc(dbD, "messes", "messA")));
    await assertFails(getDoc(doc(dbD, "users", "userB")));
    await assertFails(getDocs(query(collection(dbD, "deposits"), where("messId", "==", "messA"))));
    await assertFails(getDocs(query(collection(dbD, "monthly_reports"), where("messId", "==", "messA"))));

    // 9. Historical records & userD profile state stay intact; manager B still sees saved monthly report
    await assertSucceeds(getDoc(doc(dbB, "monthly_reports", "messA_2026-12")));
    const kickedUserSnap = await getDoc(doc(dbD, "users", "userD"));
    assert.equal(kickedUserSnap.data().activeMessId, "");

    // 10. Kicked member D can now send a join request to another mess (messB)
    await assertSucceeds(
      setDoc(doc(dbD, "join_requests", "messB_userD"), {
        messId: "messB",
        userId: "userD",
        userName: "User D",
        userPhone: "01744444444",
        userPhotoUrl: "",
        status: "pending",
        decidedBy: "",
        decidedAt: null,
        createdAt: serverTimestamp(),
      })
    );
  });

  it("enforces manager-only create/delete, active-member read, and no-update on notices and notifications", async () => {
    const dbB = testEnv.authenticatedContext("userB").firestore(DATABASE_ID); // manager of messA
    const dbC = testEnv.authenticatedContext("userC").firestore(DATABASE_ID); // outsider (messB)
    const dbD = testEnv.authenticatedContext("userD").firestore(DATABASE_ID); // active member of messA

    // Re-activate userD for messA (previous test kicked userD)
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const adminDb = ctx.firestore(DATABASE_ID);
      await updateDoc(doc(adminDb, "mess_members", "messA_userD"), { status: "active" });
      await updateDoc(doc(adminDb, "users", "userD"), { activeMessId: "messA" });
    });

    // --- NOTICES ---
    // Member D cannot create notice
    await assertFails(
      setDoc(doc(dbD, "notices", "notice_mem"), {
        messId: "messA",
        title: "Member notice",
        body: "Should fail",
        createdBy: "userD",
        createdByName: "User D",
        createdAt: serverTimestamp(),
      })
    );

    // Outsider C cannot create notice
    await assertFails(
      setDoc(doc(dbC, "notices", "notice_out"), {
        messId: "messA",
        title: "Outsider notice",
        body: "Should fail",
        createdBy: "userC",
        createdByName: "User C",
        createdAt: serverTimestamp(),
      })
    );

    // Manager B cannot create notice with extra ghost field or empty title
    await assertFails(
      setDoc(doc(dbB, "notices", "notice_bad"), {
        messId: "messA",
        title: "",
        body: "Valid body",
        createdBy: "userB",
        createdByName: "User B",
        createdAt: serverTimestamp(),
      })
    );
    await assertFails(
      setDoc(doc(dbB, "notices", "notice_ghost"), {
        messId: "messA",
        title: "Meeting",
        body: "At 9 PM",
        createdBy: "userB",
        createdByName: "User B",
        createdAt: serverTimestamp(),
        extra: "hack",
      })
    );

    // Manager B creates valid notice
    await assertSucceeds(
      setDoc(doc(dbB, "notices", "notice_1"), {
        messId: "messA",
        title: "বিদ্যুৎ বিল জমা",
        body: "আগামীকাল সকাল ১০টার মধ্যে বিদ্যুৎ বিল দিতে হবে।",
        createdBy: "userB",
        createdByName: "User B",
        createdAt: serverTimestamp(),
      })
    );

    // Active member D and Manager B can read/list; outsider C cannot
    await assertSucceeds(getDoc(doc(dbD, "notices", "notice_1")));
    await assertSucceeds(getDocs(query(collection(dbD, "notices"), where("messId", "==", "messA"))));
    await assertFails(getDoc(doc(dbC, "notices", "notice_1")));
    await assertFails(getDocs(query(collection(dbC, "notices"), where("messId", "==", "messA"))));

    // Nobody can update a notice
    await assertFails(updateDoc(doc(dbB, "notices", "notice_1"), { title: "Updated" }));
    await assertFails(updateDoc(doc(dbD, "notices", "notice_1"), { title: "Updated" }));

    // Member D and outsider C cannot delete notice; Manager B can delete
    await assertFails(deleteDoc(doc(dbD, "notices", "notice_1")));
    await assertFails(deleteDoc(doc(dbC, "notices", "notice_1")));
    await assertSucceeds(deleteDoc(doc(dbB, "notices", "notice_1")));

    // --- NOTIFICATIONS ---
    // Member D and outsider C cannot create notifications
    await assertFails(
      setDoc(doc(dbD, "notifications", "notif_mem"), {
        messId: "messA",
        title: "Fake bazar",
        body: "100",
        type: "bazar",
        createdBy: "userD",
        createdAt: serverTimestamp(),
      })
    );
    await assertFails(
      setDoc(doc(dbC, "notifications", "notif_out"), {
        messId: "messA",
        title: "Fake bazar",
        body: "100",
        type: "bazar",
        createdBy: "userC",
        createdAt: serverTimestamp(),
      })
    );

    // Invalid notification type fails
    await assertFails(
      setDoc(doc(dbB, "notifications", "notif_bad_type"), {
        messId: "messA",
        title: "Test",
        body: "Body",
        type: "unknown_type",
        createdBy: "userB",
        createdAt: serverTimestamp(),
      })
    );

    // Manager B creates valid notification
    await assertSucceeds(
      setDoc(doc(dbB, "notifications", "notif_1"), {
        messId: "messA",
        title: "বাজার যোগ করা হয়েছে — ৳500",
        body: "চাল, ডাল (User B)",
        type: "bazar",
        createdBy: "userB",
        createdAt: serverTimestamp(),
      })
    );

    // Active member D and Manager B can read/list; outsider C fails
    await assertSucceeds(getDoc(doc(dbD, "notifications", "notif_1")));
    await assertSucceeds(getDocs(query(collection(dbD, "notifications"), where("messId", "==", "messA"))));
    await assertFails(getDoc(doc(dbC, "notifications", "notif_1")));
    await assertFails(getDocs(query(collection(dbC, "notifications"), where("messId", "==", "messA"))));

    // Nobody can update or delete notifications
    await assertFails(updateDoc(doc(dbB, "notifications", "notif_1"), { title: "Tampered" }));
    await assertFails(deleteDoc(doc(dbB, "notifications", "notif_1")));
    await assertFails(deleteDoc(doc(dbD, "notifications", "notif_1")));
  });

  it("allows multi-buyer bazar_entries (3+ active members) and targeted buyer notifications", async () => {
    const dbB = testEnv.authenticatedContext("userB").firestore(DATABASE_ID); // manager of messA
    const dbD = testEnv.authenticatedContext("userD").firestore(DATABASE_ID); // active member of messA

    // Valid two-buyer create by manager
    await assertSucceeds(
      setDoc(doc(dbB, "bazar_entries", "bazar_two_buyers"), {
        messId: "messA",
        buyerId: "userB",
        buyerIds: ["userB", "userD"],
        buyerNames: ["User B", "User D"],
        date: "2026-12-22",
        items: "চাল, ডাল, মুরগি",
        amount: 1080,
        receiptPhotoUrl: "",
        receiptPhotoData: "",
        note: "",
        createdBy: "userB",
        createdAt: serverTimestamp(),
      })
    );

    // Allow 3+ buyers (no max-2 limit)
    await assertSucceeds(
      setDoc(doc(dbB, "bazar_entries", "bazar_three_buyers"), {
        messId: "messA",
        buyerId: "userB",
        buyerIds: ["userB", "userD", "userB"],
        buyerNames: ["User B", "User D", "User B"],
        date: "2026-12-22",
        items: "চাল, ডাল",
        amount: 500,
        receiptPhotoUrl: "",
        receiptPhotoData: "",
        note: "",
        createdBy: "userB",
        createdAt: serverTimestamp(),
      })
    );

    // Reject mismatched buyerIds/buyerNames lengths
    await assertFails(
      setDoc(doc(dbB, "bazar_entries", "bazar_mismatch_buyers"), {
        messId: "messA",
        buyerId: "userB",
        buyerIds: ["userB", "userD"],
        buyerNames: ["User B"],
        date: "2026-12-22",
        items: "চাল, ডাল",
        amount: 500,
        receiptPhotoUrl: "",
        receiptPhotoData: "",
        note: "",
        createdBy: "userB",
        createdAt: serverTimestamp(),
      })
    );

    // Reject outsider in buyerIds
    await assertFails(
      setDoc(doc(dbB, "bazar_entries", "bazar_outsider_buyer"), {
        messId: "messA",
        buyerId: "userB",
        buyerIds: ["userB", "userC"],
        buyerNames: ["User B", "User C"],
        date: "2026-12-22",
        items: "চাল",
        amount: 300,
        receiptPhotoUrl: "",
        receiptPhotoData: "",
        note: "",
        createdBy: "userB",
        createdAt: serverTimestamp(),
      })
    );

    // Member D cannot create bazar_entries even with valid buyerIds
    await assertFails(
      setDoc(doc(dbD, "bazar_entries", "bazar_member_create"), {
        messId: "messA",
        buyerId: "userD",
        buyerIds: ["userD"],
        buyerNames: ["User D"],
        date: "2026-12-22",
        items: "ডিম",
        amount: 150,
        receiptPhotoUrl: "",
        receiptPhotoData: "",
        note: "",
        createdBy: "userD",
        createdAt: serverTimestamp(),
      })
    );

    // Valid manager update of buyerIds/buyerNames
    await assertSucceeds(
      updateDoc(doc(dbB, "bazar_entries", "bazar_two_buyers"), {
        buyerId: "userD",
        buyerIds: ["userD"],
        buyerNames: ["User D"],
      })
    );

    // Manager creates targeted notification with targetUserId
    await assertSucceeds(
      setDoc(doc(dbB, "notifications", "notif_target_d"), {
        messId: "messA",
        title: "আজকের বাজার",
        body: "তুমি আজ এই বাজারটা করেছো — ৳1,080 (চাল, ডাল, মুরগি)",
        type: "bazar",
        targetUserId: "userD",
        createdBy: "userB",
        createdAt: serverTimestamp(),
      })
    );

    // Invalid targetUserId with slash fails
    await assertFails(
      setDoc(doc(dbB, "notifications", "notif_bad_target"), {
        messId: "messA",
        title: "আজকের বাজার",
        body: "Invalid target",
        type: "bazar",
        targetUserId: "bad/id",
        createdBy: "userB",
        createdAt: serverTimestamp(),
      })
    );
  });

  it("enforces owner-only write and owner+manager read on meal_off, permanentMealOff, and manager-targeted meal_off notifications", async () => {
    const dbB = testEnv.authenticatedContext("userB").firestore(DATABASE_ID); // manager of messA
    const dbC = testEnv.authenticatedContext("userC").firestore(DATABASE_ID); // outsider (messB)
    const dbD = testEnv.authenticatedContext("userD").firestore(DATABASE_ID); // active member of messA
    const dbE = testEnv.authenticatedContext("userE").firestore(DATABASE_ID); // second active member of messA

    // Ensure userE is an active member of messA for cross-member isolation checks
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const adminDb = ctx.firestore(DATABASE_ID);
      await setDoc(doc(adminDb, "mess_members", "messA_userE"), {
        messId: "messA",
        userId: "userE",
        role: "member",
        status: "active",
        joinedAt: new Date(Date.now() - 60000),
        userName: "User E",
      });
    });

    // 1. Member D creates own meal_off entry
    await assertSucceeds(
      setDoc(doc(dbD, "meal_off", "messA_2026-12-23_userD"), {
        userId: "userD",
        messId: "messA",
        date: "2026-12-23",
        mealsOff: ["lunch"],
        createdAt: serverTimestamp(),
      })
    );

    // 2. Member D cannot create meal_off for another member, wrong docId, empty list, or invalid slot
    await assertFails(
      setDoc(doc(dbD, "meal_off", "messA_2026-12-23_userE"), {
        userId: "userE",
        messId: "messA",
        date: "2026-12-23",
        mealsOff: ["lunch"],
        createdAt: serverTimestamp(),
      })
    );
    await assertFails(
      setDoc(doc(dbD, "meal_off", "bad_id"), {
        userId: "userD",
        messId: "messA",
        date: "2026-12-24",
        mealsOff: ["dinner"],
        createdAt: serverTimestamp(),
      })
    );
    await assertFails(
      setDoc(doc(dbD, "meal_off", "messA_2026-12-24_userD"), {
        userId: "userD",
        messId: "messA",
        date: "2026-12-24",
        mealsOff: [],
        createdAt: serverTimestamp(),
      })
    );
    await assertFails(
      setDoc(doc(dbD, "meal_off", "messA_2026-12-24_userD"), {
        userId: "userD",
        messId: "messA",
        date: "2026-12-24",
        mealsOff: ["guest"],
        createdAt: serverTimestamp(),
      })
    );

    // 3. Manager B cannot create meal_off for member D
    await assertFails(
      setDoc(doc(dbB, "meal_off", "messA_2026-12-25_userD"), {
        userId: "userD",
        messId: "messA",
        date: "2026-12-25",
        mealsOff: ["breakfast"],
        createdAt: serverTimestamp(),
      })
    );

    // 4. Owner D & Manager B can read; co-member E and outsider C cannot read
    await assertSucceeds(getDoc(doc(dbD, "meal_off", "messA_2026-12-23_userD")));
    await assertSucceeds(getDoc(doc(dbB, "meal_off", "messA_2026-12-23_userD")));
    await assertSucceeds(getDocs(query(collection(dbD, "meal_off"), where("messId", "==", "messA"), where("userId", "==", "userD"))));
    await assertSucceeds(getDocs(query(collection(dbB, "meal_off"), where("messId", "==", "messA"))));
    await assertFails(getDoc(doc(dbE, "meal_off", "messA_2026-12-23_userD")));
    await assertFails(getDoc(doc(dbC, "meal_off", "messA_2026-12-23_userD")));
    await assertFails(getDocs(query(collection(dbD, "meal_off"), where("messId", "==", "messA"))));

    // 5. Member D can update own mealsOff; Manager B and member E cannot
    await assertSucceeds(
      updateDoc(doc(dbD, "meal_off", "messA_2026-12-23_userD"), {
        mealsOff: ["lunch", "dinner"],
      })
    );
    await assertFails(
      updateDoc(doc(dbB, "meal_off", "messA_2026-12-23_userD"), {
        mealsOff: ["breakfast"],
      })
    );
    await assertFails(
      updateDoc(doc(dbE, "meal_off", "messA_2026-12-23_userD"), {
        mealsOff: ["breakfast"],
      })
    );

    // 6. Member D updates own permanentMealOff; cannot update other's or invalid slot
    await assertSucceeds(
      updateDoc(doc(dbD, "mess_members", "messA_userD"), {
        permanentMealOff: ["breakfast"],
      })
    );
    await assertSucceeds(
      updateDoc(doc(dbD, "mess_members", "messA_userD"), {
        permanentMealOff: [],
      })
    );
    await assertFails(
      updateDoc(doc(dbD, "mess_members", "messA_userD"), {
        permanentMealOff: ["guest"],
      })
    );
    await assertFails(
      updateDoc(doc(dbE, "mess_members", "messA_userD"), {
        permanentMealOff: ["breakfast"],
      })
    );
    await assertFails(
      updateDoc(doc(dbB, "mess_members", "messA_userD"), {
        permanentMealOff: ["breakfast"],
      })
    );

    // 7. Member D can create meal_off notification targeting Manager B ONLY
    await assertSucceeds(
      setDoc(doc(dbD, "notifications", "notif_meal_off_ok"), {
        messId: "messA",
        title: "মিল ছুটি",
        body: "User D ২৩ ডিসেম্বর দুপুরের খাবার বন্ধ করেছে।",
        type: "meal_off",
        targetUserId: "userB",
        createdBy: "userD",
        createdAt: serverTimestamp(),
      })
    );
    // Cannot target co-member E
    await assertFails(
      setDoc(doc(dbD, "notifications", "notif_meal_off_wrong_target"), {
        messId: "messA",
        title: "মিল ছুটি",
        body: "Bad target",
        type: "meal_off",
        targetUserId: "userE",
        createdBy: "userD",
        createdAt: serverTimestamp(),
      })
    );
    // Cannot omit targetUserId
    await assertFails(
      setDoc(doc(dbD, "notifications", "notif_meal_off_broadcast"), {
        messId: "messA",
        title: "মিল ছুটি",
        body: "Broadcast",
        type: "meal_off",
        createdBy: "userD",
        createdAt: serverTimestamp(),
      })
    );
    // Cannot spoof another notification type even targeting manager
    await assertFails(
      setDoc(doc(dbD, "notifications", "notif_meal_off_wrong_type"), {
        messId: "messA",
        title: "Fake",
        body: "Fake",
        type: "bazar",
        targetUserId: "userB",
        createdBy: "userD",
        createdAt: serverTimestamp(),
      })
    );

    // 8. Member D deletes own meal_off; Manager B and member E cannot
    await assertFails(deleteDoc(doc(dbB, "meal_off", "messA_2026-12-23_userD")));
    await assertFails(deleteDoc(doc(dbE, "meal_off", "messA_2026-12-23_userD")));
    await assertSucceeds(deleteDoc(doc(dbD, "meal_off", "messA_2026-12-23_userD")));
  });

  it("enforces manager-only control over mess rules, meal-off cutoffs, pinned notices, and bazar duties", async () => {
    const dbB = testEnv.authenticatedContext("userB").firestore(DATABASE_ID); // Manager of messA
    const dbD = testEnv.authenticatedContext("userD").firestore(DATABASE_ID); // Member of messA
    const dbC = testEnv.authenticatedContext("userC").firestore(DATABASE_ID); // Outsider (messB)

    // 1. Manager B saves rules and meal-off cutoffs; member D cannot; invalid HH:mm fails
    await assertSucceeds(
      setDoc(
        doc(dbB, "mess_settings", "messA"),
        {
          minimumMeal: 30,
          rulesText: "1. Pay before 5th.",
          breakfastCutoff: "07:00",
          lunchCutoff: "10:30",
          dinnerCutoff: "17:00",
        },
        { merge: true }
      )
    );
    await assertFails(
      setDoc(
        doc(dbD, "mess_settings", "messA"),
        { minimumMeal: 30, rulesText: "Hacked" },
        { merge: true }
      )
    );
    await assertFails(
      setDoc(
        doc(dbB, "mess_settings", "messA"),
        { minimumMeal: 30, breakfastCutoff: "25:99" },
        { merge: true }
      )
    );

    // 2. Manager B creates notice with pinned=false and pins it; member D cannot pin
    await assertSucceeds(
      setDoc(doc(dbB, "notices", "notice_pin_test"), {
        messId: "messA",
        title: "Pinned Notice",
        body: "Important mess meeting tonight.",
        pinned: false,
        createdBy: "userB",
        createdByName: "User B",
        createdAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      updateDoc(doc(dbB, "notices", "notice_pin_test"), { pinned: true })
    );
    await assertFails(
      updateDoc(doc(dbD, "notices", "notice_pin_test"), { pinned: false })
    );
    await assertFails(
      updateDoc(doc(dbB, "notices", "notice_pin_test"), { title: "Edited title" })
    );

    // 3. Manager B creates, updates, and deletes bazar_duties; member D can read but not mutate; outsider C cannot read
    await assertSucceeds(
      setDoc(doc(dbB, "bazar_duties", "messA_2026-12-30"), {
        messId: "messA",
        date: "2026-12-30",
        assignedUserIds: ["userD", "userB"],
        note: "Buy rice and fish",
        createdBy: "userB",
        createdAt: serverTimestamp(),
      })
    );
    await assertSucceeds(getDoc(doc(dbD, "bazar_duties", "messA_2026-12-30")));
    await assertFails(getDoc(doc(dbC, "bazar_duties", "messA_2026-12-30")));
    await assertFails(
      setDoc(doc(dbD, "bazar_duties", "messA_2026-12-31"), {
        messId: "messA",
        date: "2026-12-31",
        assignedUserIds: ["userD"],
        note: "",
        createdBy: "userD",
        createdAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      setDoc(doc(dbB, "bazar_duties", "messA_2026-12-30"), {
        messId: "messA",
        date: "2026-12-30",
        assignedUserIds: ["userD"],
        note: "Updated duty",
        createdBy: "userB",
        createdAt: serverTimestamp(),
      })
    );
    await assertFails(deleteDoc(doc(dbD, "bazar_duties", "messA_2026-12-30")));
    await assertSucceeds(deleteDoc(doc(dbB, "bazar_duties", "messA_2026-12-30")));
  });

  it("allows signed-in users to read app_config/update and blocks unauthenticated reads, listing, and client writes", async () => {
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const adminDb = ctx.firestore(DATABASE_ID);
      await setDoc(doc(adminDb, "app_config", "update"), {
        latestVersionCode: 2,
        latestVersionName: "1.1",
        minRequiredVersionCode: 2,
        downloadUrl: "https://drive.google.com/file/d/example/view",
        forceUpdate: true,
        releaseNotesBn: "নতুন আপডেট পাওয়া গেছে।",
        releaseNotesEn: "New update available.",
      });
    });

    const dbAnon = testEnv.unauthenticatedContext().firestore(DATABASE_ID);
    const dbB = testEnv.authenticatedContext("userB").firestore(DATABASE_ID);
    const dbD = testEnv.authenticatedContext("userD").firestore(DATABASE_ID);

    // Unauthenticated users cannot read app_config/update
    await assertFails(getDoc(doc(dbAnon, "app_config", "update")));

    // Signed-in users can read app_config/update
    await assertSucceeds(getDoc(doc(dbB, "app_config", "update")));
    await assertSucceeds(getDoc(doc(dbD, "app_config", "update")));

    // Listing app_config collection is denied
    await assertFails(getDocs(collection(dbD, "app_config")));

    // Client writes/updates/deletes are strictly denied even for a mess manager
    await assertFails(
      setDoc(doc(dbB, "app_config", "update"), {
        latestVersionCode: 99,
        downloadUrl: "https://evil.example/apk",
        forceUpdate: true,
      })
    );
    await assertFails(
      updateDoc(doc(dbB, "app_config", "update"), { forceUpdate: false })
    );
    await assertFails(deleteDoc(doc(dbB, "app_config", "update")));
  });
});

