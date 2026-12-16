<?php

namespace App\Access;

/** Gates over one company: use as `can:company.view,empresa` on routes. */
enum CompanyPermission: string
{
    /** See accounts, entries and reports. */
    case View = 'company.view';

    /** Change accounts, entry types and entries. */
    case KeepBooks = 'company.books';

    /** Edit or delete the company and decide who has access. */
    case Manage = 'company.manage';
}
