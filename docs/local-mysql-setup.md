# Local MySQL setup (one-time)

You already have MySQL Server 8.0 running as a Windows service (`MySQL80`, port 3306) and
MySQL Workbench installed, so Docker isn't needed for local dev — `docker-compose.yml` is kept
for anyone without a local MySQL, and that's also what Phase 9 (deployment) will build on.

LifeLink needs its own database and a dedicated (non-root) user. Run this once, with **your own**
MySQL root password — I never see or store it.

**Option A — MySQL Workbench (GUI, easiest):** open Workbench, connect to your local instance
(port 3306), open a new SQL tab, paste and run:

```sql
CREATE DATABASE IF NOT EXISTS lifelink_dev CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS 'lifelink'@'localhost' IDENTIFIED BY 'lifelink';
GRANT ALL PRIVILEGES ON lifelink_dev.* TO 'lifelink'@'localhost';
FLUSH PRIVILEGES;
```

**Option B — command line**, in PowerShell (it will prompt for your MySQL root password):

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p -e "CREATE DATABASE IF NOT EXISTS lifelink_dev CHARACTER SET utf8mb4; CREATE USER IF NOT EXISTS 'lifelink'@'localhost' IDENTIFIED BY 'lifelink'; GRANT ALL PRIVILEGES ON lifelink_dev.* TO 'lifelink'@'localhost'; FLUSH PRIVILEGES;"
```

These credentials (`lifelink` / `lifelink`) match the defaults in `.env.example` /
`application-dev.yml` and only work for localhost — fine for local dev, never use them in prod.
