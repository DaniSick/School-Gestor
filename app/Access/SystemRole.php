<?php

namespace App\Access;

/** Role across the whole application (ids of the `roles` table). */
enum SystemRole: int
{
    /** Manages users and acts as owner of every company. */
    case SuperAdmin = 1;
    case User = 2;
}
