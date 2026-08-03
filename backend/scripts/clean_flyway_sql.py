from pathlib import Path

INPUT = Path("workpulse_schema.sql")
OUTPUT = Path("src/main/resources/db/migration/V1__init.sql")

skip_prefixes = (
    "--",
    "SET ",
    "SELECT pg_catalog",
    "\\",
    "ALTER TABLE",
    "ALTER SEQUENCE",
    "ALTER INDEX",
    "COMMENT ON",
    "REVOKE",
    "GRANT",
)

with INPUT.open("r", encoding="utf-8") as infile, \
        OUTPUT.open("w", encoding="utf-8") as outfile:

    outfile.write("-- Flyway Initial Migration\n\n")

    for line in infile:

        stripped = line.strip()

        if stripped == "":
            outfile.write("\n")
            continue

        if stripped.startswith(skip_prefixes):
            continue

        outfile.write(line)

print(f"Created: {OUTPUT}")