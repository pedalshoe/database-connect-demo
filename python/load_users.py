import os, json, sys
import psycopg

# Usage: python load_users.py users.json
def read_input():
    if len(sys.argv) == 2:
        with open(sys.argv[1], "r", encoding="utf-8") as f:
            return json.load(f)
    # fallback: inline sample
    return [
        {"email": "ada@example.com", "display_name": "Ada Lovelace"},
        {"email": "grace@example.com", "display_name": "Grace Hopper"},
    ]

def main():
    data = read_input()
    if not isinstance(data, list):
        raise ValueError("JSON must be an array of objects")

    conn_str = (
        f"host={os.getenv('PGHOST','localhost')} "
        f"port={os.getenv('PGPORT','5432')} "
        f"user={os.getenv('PGUSER','postgres')} "
        f"password={os.getenv('PGPASSWORD','postgres')} "
        f"dbname={os.getenv('PGDATABASE','postgres')}"
    )

    upsert_sql = """
    INSERT INTO app.users (email, display_name)
    VALUES (%s, %s)
    ON CONFLICT (email)
      DO UPDATE SET display_name = EXCLUDED.display_name
    RETURNING id, email, display_name, created_at;
    """

    with psycopg.connect(conn_str) as conn:
        with conn.cursor() as cur:
            for row in data:
                email = row.get("email")
                display_name = row.get("display_name")
                if not email or not display_name:
                    continue  # or raise
                cur.execute(upsert_sql, (email, display_name))
                rec = cur.fetchone()
                print(f"Insert/Updated id={rec[0]} email={rec[1]} name={rec[2]} created_at={rec[3]}")

if __name__ == "__main__":
    main()

