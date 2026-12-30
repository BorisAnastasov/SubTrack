import { useEffect, useState } from "react";
import { apiRequest } from "../api.js";

const PAGE_SIZE = 10;

export function AdminUsersPage({ auth }) {
  const [usersPage, setUsersPage] = useState(null);
  const [searchInput, setSearchInput] = useState("");
  const [search, setSearch] = useState("");
  const [fromDate, setFromDate] = useState("");
  const [toDate, setToDate] = useState("");
  const [sortDirection, setSortDirection] = useState("DESC");
  const [page, setPage] = useState(0);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [isCreating, setIsCreating] = useState(false);
  const [refreshKey, setRefreshKey] = useState(0);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setPage(0);
      setSearch(searchInput.trim());
    }, 250);
    return () => window.clearTimeout(timer);
  }, [searchInput]);

  useEffect(() => {
    let active = true;
    setIsLoading(true);
    setError("");

    const query = new URLSearchParams({
      search,
      page: String(page),
      size: String(PAGE_SIZE),
      sortDirection,
    });
    if (fromDate) query.set("fromDate", fromDate);
    if (toDate) query.set("toDate", toDate);
    apiRequest(`/admin/users?${query}`, auth.accessToken)
      .then((result) => {
        if (active) setUsersPage(result);
      })
      .catch((requestError) => {
        if (active) setError(requestError.message || "Could not load users.");
      })
      .finally(() => {
        if (active) setIsLoading(false);
      });

    return () => {
      active = false;
    };
  }, [auth.accessToken, fromDate, page, refreshKey, search, sortDirection, toDate]);

  async function handleCreateUser(event) {
    event.preventDefault();
    setError("");
    setNotice("");
    setIsCreating(true);
    try {
      await apiRequest("/admin/users", auth.accessToken, {
        method: "POST",
        body: JSON.stringify({ email, password }),
      });
      setEmail("");
      setPassword("");
      setPage(0);
      setSearchInput("");
      setSearch("");
      setRefreshKey((current) => current + 1);
      setNotice("User created successfully.");
    } catch (requestError) {
      setError(requestError.message || "Could not create user.");
    } finally {
      setIsCreating(false);
    }
  }

  async function handleDeleteUser(user) {
    if (!window.confirm(`Permanently delete ${user.email} and all of their SubTrack data?`)) {
      return;
    }

    setError("");
    setNotice("");
    try {
      await apiRequest(`/admin/users/${user.id}`, auth.accessToken, { method: "DELETE" });
      setNotice(`${user.email} was deleted.`);
      if (usersPage?.content.length === 1 && page > 0) {
        setPage(page - 1);
      } else {
        setUsersPage((current) => current && ({
          ...current,
          content: current.content.filter((item) => item.id !== user.id),
          totalElements: current.totalElements - 1,
          numberOfElements: current.numberOfElements - 1,
          totalPages: Math.ceil((current.totalElements - 1) / PAGE_SIZE),
        }));
      }
    } catch (requestError) {
      setError(requestError.message || "Could not delete user.");
    }
  }

  const totalPages = usersPage?.totalPages ?? 0;
  const start = usersPage?.totalElements
    ? page * PAGE_SIZE + 1
    : 0;
  const end = usersPage
    ? Math.min((page + 1) * PAGE_SIZE, usersPage.totalElements)
    : 0;

  return (
    <section className="mx-auto w-full max-w-[1080px] py-10 max-[620px]:py-7">
      <div className="mb-8 flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="mb-2 text-[11px] font-bold uppercase tracking-[0.18em] text-primary">Administration</p>
          <h1 className="m-0 text-[30px] font-bold tracking-[-0.04em] text-foreground max-[620px]:text-[26px]">User management</h1>
          <p className="mb-0 mt-2 text-[13px] text-muted">Create accounts, search the directory, and manage existing users.</p>
        </div>
        <div className="rounded-lg border border-border bg-surface px-4 py-3 text-right">
          <p className="m-0 text-[11px] text-muted">Total users</p>
          <p className="m-0 mt-1 text-[20px] font-bold text-foreground">{usersPage?.totalElements ?? "—"}</p>
        </div>
      </div>

      {error && <div role="alert" className="mb-5 rounded-md border border-danger/25 bg-danger/5 px-4 py-3 text-[13px] text-danger">{error}</div>}
      {notice && <div role="status" className="mb-5 rounded-md border border-primary/20 bg-primary/5 px-4 py-3 text-[13px] text-primary-hover">{notice}</div>}

      <form onSubmit={handleCreateUser} className="mb-7 rounded-xl border border-border bg-surface p-5 shadow-sm">
        <h2 className="m-0 text-[16px] font-bold text-foreground">Create user</h2>
        <p className="mb-4 mt-1 text-[12px] text-muted">New accounts are verified and receive the standard user role.</p>
        <div className="grid grid-cols-[minmax(0,1fr)_minmax(0,1fr)_auto] items-end gap-3 max-[700px]:grid-cols-1">
          <label className="block text-[12px] font-semibold text-foreground">
            Email
            <input
              type="email"
              required
              maxLength={255}
              autoComplete="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              className="mt-1.5 block w-full rounded-md border border-border bg-background px-3 py-2.5 text-[13px] font-normal text-foreground outline-none focus:border-primary"
              placeholder="user@example.com"
            />
          </label>
          <label className="block text-[12px] font-semibold text-foreground">
            Temporary password
            <input
              type="password"
              required
              minLength={6}
              maxLength={20}
              autoComplete="new-password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              className="mt-1.5 block w-full rounded-md border border-border bg-background px-3 py-2.5 text-[13px] font-normal text-foreground outline-none focus:border-primary"
              placeholder="6–20 characters"
            />
          </label>
          <button
            type="submit"
            disabled={isCreating}
            className="rounded-md bg-primary px-4 py-2.5 text-[12px] font-bold text-white transition hover:bg-primary-hover disabled:cursor-not-allowed disabled:opacity-60"
          >
            {isCreating ? "Creating…" : "Create user"}
          </button>
        </div>
      </form>

      <div className="overflow-hidden rounded-xl border border-border bg-surface shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-border px-5 py-4">
          <div>
            <h2 className="m-0 text-[15px] font-bold text-foreground">All users</h2>
            <p className="m-0 mt-1 text-[11px] text-muted">
              {usersPage ? `Showing ${start}–${end} of ${usersPage.totalElements}` : "Loading user directory"}
            </p>
          </div>
          <label className="relative block w-full max-w-[300px]">
            <span className="sr-only">Search users by email</span>
            <input
              type="search"
              value={searchInput}
              onChange={(event) => setSearchInput(event.target.value)}
              className="w-full rounded-md border border-border bg-background px-3 py-2 text-[12px] text-foreground outline-none focus:border-primary"
              placeholder="Search by email"
            />
          </label>
          <label className="block text-[11px] font-semibold text-muted">
            <span className="sr-only">Sort users by join date</span>
            <select
              aria-label="Sort users by join date"
              value={sortDirection}
              onChange={(event) => {
                setSortDirection(event.target.value);
                setPage(0);
              }}
              className="rounded-md border border-border bg-background px-3 py-2 text-[12px] text-foreground outline-none focus:border-primary"
            >
              <option value="DESC">Newest first</option>
              <option value="ASC">Oldest first</option>
            </select>
          </label>
          <label className="block text-[11px] font-semibold text-muted">
            Joined on or after
            <input
              aria-label="Filter users joined on or after"
              type="date"
              value={fromDate}
              max={toDate || undefined}
              onChange={(event) => {
                setFromDate(event.target.value);
                setPage(0);
              }}
              className="ml-2 rounded-md border border-border bg-background px-3 py-2 text-[12px] text-foreground outline-none focus:border-primary"
            />
          </label>
          <label className="block text-[11px] font-semibold text-muted">
            Joined on or before
            <input
              aria-label="Filter users joined on or before"
              type="date"
              value={toDate}
              min={fromDate || undefined}
              onChange={(event) => {
                setToDate(event.target.value);
                setPage(0);
              }}
              className="ml-2 rounded-md border border-border bg-background px-3 py-2 text-[12px] text-foreground outline-none focus:border-primary"
            />
          </label>
          {(fromDate || toDate) && (
            <button
              type="button"
              onClick={() => {
                setFromDate("");
                setToDate("");
                setPage(0);
              }}
              className="rounded-md border border-border px-3 py-2 text-[11px] font-semibold text-muted transition hover:bg-background"
            >
              Clear dates
            </button>
          )}
        </div>

        <div className="overflow-x-auto">
          <table className="w-full min-w-[620px] border-collapse text-left">
            <thead className="bg-background/70">
              <tr className="text-[10px] font-bold uppercase tracking-[0.12em] text-muted">
                <th className="px-5 py-3">User</th>
                <th className="px-5 py-3">Role</th>
                <th className="px-5 py-3">Status</th>
                <th className="px-5 py-3">Joined</th>
                <th className="px-5 py-3 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-border">
              {isLoading && (
                <tr><td colSpan="5" className="px-5 py-10 text-center text-[13px] text-muted">Loading users…</td></tr>
              )}
              {!isLoading && usersPage?.content.length === 0 && (
                <tr><td colSpan="5" className="px-5 py-10 text-center text-[13px] text-muted">No users match your search.</td></tr>
              )}
              {!isLoading && usersPage?.content.map((user) => {
                const isCurrentAdmin = user.id === auth.id;
                return (
                  <tr key={user.id} className="text-[12px] text-foreground">
                    <td className="px-5 py-3.5 font-semibold">{user.email}</td>
                    <td className="px-5 py-3.5">
                      {user.roles.includes("ROLE_ADMIN") ? "Admin" : "User"}
                    </td>
                    <td className="px-5 py-3.5">
                      <span className={`rounded-full px-2.5 py-1 text-[10px] font-semibold ${user.verified ? "bg-primary/10 text-primary-hover" : "bg-amber-500/10 text-amber-700"}`}>
                        {user.verified ? "Verified" : "Unverified"}
                      </span>
                    </td>
                    <td className="px-5 py-3.5 text-muted">
                      {user.createdAt ? new Date(user.createdAt).toLocaleDateString() : "—"}
                    </td>
                    <td className="px-5 py-3.5 text-right">
                      <button
                        type="button"
                        disabled={isCurrentAdmin}
                        title={isCurrentAdmin ? "You cannot delete your own account" : "Delete user"}
                        onClick={() => handleDeleteUser(user)}
                        className="rounded-md border border-danger/25 px-3 py-1.5 text-[11px] font-semibold text-danger transition hover:bg-danger/5 disabled:cursor-not-allowed disabled:opacity-40"
                      >
                        Delete
                      </button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>

        <div className="flex items-center justify-between border-t border-border px-5 py-3.5">
          <span className="text-[11px] text-muted">{totalPages ? `Page ${page + 1} of ${totalPages}` : "No pages"}</span>
          <div className="flex gap-2">
            <button
              type="button"
              onClick={() => setPage((current) => Math.max(0, current - 1))}
              disabled={page === 0 || isLoading}
              className="rounded-md border border-border px-3 py-1.5 text-[11px] font-semibold text-foreground disabled:cursor-not-allowed disabled:opacity-40"
            >
              Previous
            </button>
            <button
              type="button"
              onClick={() => setPage((current) => Math.min(totalPages - 1, current + 1))}
              disabled={page >= totalPages - 1 || isLoading}
              className="rounded-md border border-border px-3 py-1.5 text-[11px] font-semibold text-foreground disabled:cursor-not-allowed disabled:opacity-40"
            >
              Next
            </button>
          </div>
        </div>
      </div>
    </section>
  );
}
